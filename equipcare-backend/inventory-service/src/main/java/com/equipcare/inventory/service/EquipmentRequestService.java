package com.equipcare.inventory.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.CreateRequestRequest;
import com.equipcare.inventory.dto.DecisionRequest;
import com.equipcare.inventory.dto.RequestResponse;
import com.equipcare.inventory.entity.EquipmentModel;
import com.equipcare.inventory.entity.EquipmentRequest;
import com.equipcare.inventory.enums.AlertSeverity;
import com.equipcare.inventory.enums.AuditAction;
import com.equipcare.inventory.enums.RecordStatus;
import com.equipcare.inventory.enums.RequestDecision;
import com.equipcare.inventory.enums.RequestPriority;
import com.equipcare.inventory.enums.RequestStatus;
import com.equipcare.inventory.repository.EquipmentModelRepository;
import com.equipcare.inventory.repository.EquipmentRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Equipment requests: a Hospital Manager asks, the Inventory Manager decides.
 * Ported from Engine.submitHospitalRequest and Engine.processRequestDecision (shared/core.js).
 * The ALLOCATE decision is long, so it lives in AllocationService.
 */
@Service
public class EquipmentRequestService {

    private final EquipmentRequestRepository requestRepository;
    private final EquipmentModelRepository modelRepository;
    private final AllocationService allocationService;
    private final SharingResponseAssembler responseAssembler;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final OrgLookupService orgLookupService;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;
    private final int defaultRequiredDays;
    private final int maxQuantity;

    public EquipmentRequestService(EquipmentRequestRepository requestRepository,
                                   EquipmentModelRepository modelRepository,
                                   AllocationService allocationService,
                                   SharingResponseAssembler responseAssembler,
                                   HospitalAccessGuard hospitalAccessGuard,
                                   OrgLookupService orgLookupService,
                                   AuditLogSender auditLogSender,
                                   NotificationSender notificationSender,
                                   Clock clock,
                                   @Value("${app.request.default-required-days}") int defaultRequiredDays,
                                   @Value("${app.request.max-quantity}") int maxQuantity) {
        this.requestRepository = requestRepository;
        this.modelRepository = modelRepository;
        this.allocationService = allocationService;
        this.responseAssembler = responseAssembler;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.orgLookupService = orgLookupService;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
        this.defaultRequiredDays = defaultRequiredDays;
        this.maxQuantity = maxQuantity;
    }

    // ------------------------------------------------------------------
    // Reading
    // ------------------------------------------------------------------

    /** Newest first. All filters are optional. A Hospital Manager always gets only their own hospital. */
    @Transactional(readOnly = true)
    public List<RequestResponse> listRequests(RequestStatus status, String requestedHospitalId, RequestPriority priority) {
        String hospitalId = hospitalAccessGuard.resolveHospitalFilter(emptyToNull(requestedHospitalId));

        List<EquipmentRequest> requests;
        if (hospitalId == null) {
            requests = requestRepository.findAllByOrderByCreatedAtDescRequestIdDesc();
        } else {
            requests = requestRepository.findByHospitalIdOrderByCreatedAtDescRequestIdDesc(hospitalId);
        }

        List<RequestResponse> requestResponses = new ArrayList<>();
        for (EquipmentRequest request : requests) {
            boolean statusMatches = status == null || status == request.getStatus();
            boolean priorityMatches = priority == null || priority == request.getPriority();
            if (statusMatches && priorityMatches) {
                requestResponses.add(responseAssembler.toRequestResponse(request));
            }
        }
        return requestResponses;
    }

    @Transactional(readOnly = true)
    public RequestResponse getRequest(String requestId) {
        EquipmentRequest request = findRequest(requestId);
        hospitalAccessGuard.checkOwnHospital(request.getHospitalId(), InventoryConstants.OTHER_HOSPITAL_REQUEST_MESSAGE);
        return responseAssembler.toRequestResponse(request);
    }

    /** Finds a request or answers 404. */
    public EquipmentRequest findRequest(String requestId) {
        return requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Request", requestId));
    }

    // ------------------------------------------------------------------
    // Hospital Manager actions
    // ------------------------------------------------------------------

    /** A Hospital Manager asks for equipment. The hospital comes from the login token and must be ACTIVE. */
    @Transactional
    public RequestResponse createRequest(CreateRequestRequest body) {
        String hospitalId = hospitalAccessGuard.getOwnHospitalId();
        orgLookupService.checkHospitalIsActive(hospitalId);

        EquipmentModel model = findActiveModel(body.getModelId());
        checkQuantity(body.getQuantity());
        LocalDate requiredBy = resolveRequiredBy(body.getRequiredBy());

        LocalDateTime now = LocalDateTime.now(clock);
        EquipmentRequest request = new EquipmentRequest();
        request.setRequestId(String.format(InventoryConstants.REQUEST_ID_FORMAT, requestRepository.getNextRequestNumber()));
        request.setHospitalId(hospitalId);
        request.setRequestedBy(CurrentUserHelper.getCurrentUser().getUserId());
        request.setModel(model);
        request.setCategory(model.getCategory());
        request.setQuantity(body.getQuantity());
        request.setFulfilledQuantity(0);
        request.setPriority(body.getPriority() == null ? RequestPriority.NORMAL : body.getPriority());
        request.setPurpose(body.getPurpose().trim());
        request.setRequiredBy(requiredBy);
        request.setSpecialSpecifications(emptyToNull(body.getSpecialSpecifications()));
        request.setNotes(emptyToNull(body.getNotes()));
        request.setStatus(RequestStatus.PENDING);
        request.setCreatedAt(now);
        request.setUpdatedAt(now);
        requestRepository.save(request);

        sendNewRequestMessages(request);
        return responseAssembler.toRequestResponse(request);
    }

    /** The Hospital Manager withdraws their own request, only before anything was allocated. */
    @Transactional
    public RequestResponse cancelRequest(String requestId, String reason) {
        EquipmentRequest request = findRequest(requestId);
        hospitalAccessGuard.checkOwnHospital(request.getHospitalId(), InventoryConstants.OTHER_HOSPITAL_REQUEST_MESSAGE);
        if (!RequestStatus.CANCELLABLE_STATUSES.contains(request.getStatus())) {
            throw new BusinessException("Only PENDING or AWAITING_AVAILABILITY requests can be cancelled (status is "
                    + request.getStatus() + ")");
        }

        String cleanReason = emptyToNull(reason);
        request.setStatus(RequestStatus.CANCELLED);
        request.setDecisionNotes(cleanReason);
        request.setUpdatedAt(LocalDateTime.now(clock));
        requestRepository.save(request);

        auditLogSender.sendAudit(AuditAction.REQUEST_CANCELLED, InventoryConstants.AUDIT_ENTITY_REQUEST, requestId,
                request.getHospitalId() + " cancelled " + requestId + addReason(cleanReason));
        notificationSender.sendToRoles(List.of(RoleConstants.INVENTORY_MANAGER), AlertSeverity.INFO,
                "Request " + requestId + " cancelled",
                request.getHospitalId() + " cancelled its request for " + request.getModel().getEquipmentName() + addReason(cleanReason),
                InventoryConstants.LINK_INVENTORY_REQUESTS, requestId);
        return responseAssembler.toRequestResponse(request);
    }

    // ------------------------------------------------------------------
    // Inventory Manager decision
    // ------------------------------------------------------------------

    /** ALLOCATE (see AllocationService), REJECT or AWAIT_AVAILABILITY. Only open requests can be decided. */
    @Transactional
    public RequestResponse decide(String requestId, DecisionRequest decision) {
        EquipmentRequest request = findRequest(requestId);
        if (!RequestStatus.OPEN_STATUSES.contains(request.getStatus())) {
            throw new BusinessException("Request " + requestId + " is " + request.getStatus() + " and cannot be changed");
        }

        if (decision.getDecision() == RequestDecision.ALLOCATE) {
            allocationService.allocate(request, decision);
        } else {
            applyRejectOrWait(request, decision);
        }
        return responseAssembler.toRequestResponse(request);
    }

    /** REJECT -> REJECTED, AWAIT_AVAILABILITY -> AWAITING_AVAILABILITY. The Hospital Manager is told. */
    private void applyRejectOrWait(EquipmentRequest request, DecisionRequest decision) {
        boolean reject = decision.getDecision() == RequestDecision.REJECT;
        String notes = emptyToNull(decision.getNotes());
        LocalDateTime now = LocalDateTime.now(clock);

        request.setStatus(reject ? RequestStatus.REJECTED : RequestStatus.AWAITING_AVAILABILITY);
        request.setDecisionNotes(notes);
        request.setDecidedBy(CurrentUserHelper.getCurrentUser().getUserId());
        request.setDecidedAt(now);
        request.setUpdatedAt(now);
        requestRepository.save(request);

        String requestId = request.getRequestId();
        AuditAction auditAction = reject ? AuditAction.REQUEST_REJECTED : AuditAction.REQUEST_AWAITING_AVAILABILITY;
        AlertSeverity severity = reject ? AlertSeverity.WARNING : AlertSeverity.INFO;
        String message = "Request " + requestId + " is now " + request.getStatus() + addReason(notes);

        auditLogSender.sendAudit(auditAction, InventoryConstants.AUDIT_ENTITY_REQUEST, requestId, message);
        notificationSender.sendToHospitalManager(request.getHospitalId(), severity,
                "Request " + requestId + " " + request.getStatus(), message,
                InventoryConstants.LINK_HOSPITAL_REQUESTS, requestId);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private EquipmentModel findActiveModel(String modelId) {
        EquipmentModel model = modelRepository.findById(modelId.trim())
                .orElseThrow(() -> new BusinessException("Model not found: " + modelId));
        if (model.getStatus() != RecordStatus.ACTIVE) {
            throw new BusinessException("Model " + modelId + " is inactive");
        }
        return model;
    }

    private void checkQuantity(int quantity) {
        if (quantity < 1 || quantity > maxQuantity) {
            throw new BusinessException("Quantity must be between 1 and " + maxQuantity);
        }
    }

    /** Empty = today + default days. A date in the past is not allowed. */
    private LocalDate resolveRequiredBy(LocalDate requiredBy) {
        LocalDate today = LocalDate.now(clock);
        if (requiredBy == null) {
            return today.plusDays(defaultRequiredDays);
        }
        if (requiredBy.isBefore(today)) {
            throw new BusinessException("Required-by date cannot be in the past");
        }
        return requiredBy;
    }

    /** Audit log + bell for the Inventory Manager (URGENT requests get an URGENT bell). */
    private void sendNewRequestMessages(EquipmentRequest request) {
        String requestId = request.getRequestId();
        String summary = request.getHospitalId() + " requested " + request.getQuantity() + " x "
                + request.getModel().getEquipmentName() + " (" + request.getPriority() + ")";
        AlertSeverity severity = AlertSeverity.INFO;
        if (request.getPriority() == RequestPriority.URGENT) {
            severity = AlertSeverity.URGENT;
        }

        auditLogSender.sendAudit(AuditAction.REQUEST_SUBMITTED, InventoryConstants.AUDIT_ENTITY_REQUEST, requestId, summary);
        notificationSender.sendToRoles(List.of(RoleConstants.INVENTORY_MANAGER), severity,
                "New " + request.getPriority() + " request " + requestId, summary,
                InventoryConstants.LINK_INVENTORY_REQUEST_DETAIL + requestId, requestId);
    }

    private String addReason(String reason) {
        if (reason == null) {
            return "";
        }
        return ". Reason: " + reason;
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
