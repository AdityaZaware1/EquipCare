package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.CreateExtensionRequest;
import com.equipcare.rental.dto.ExtensionResponse;
import com.equipcare.rental.dto.RentalDecisionRequest;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.RentalExtension;
import com.equipcare.rental.entity.RentalRequest;
import com.equipcare.rental.enums.AlertSeverity;
import com.equipcare.rental.enums.AuditAction;
import com.equipcare.rental.enums.ExtensionStatus;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.mapper.RentalOperationsMapper;
import com.equipcare.rental.repository.RentalExtensionRepository;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.RentalRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Rental extensions (fixes prototype bug #18: the prototype changed the end date at once).
 * The renter asks, the owning Hospital Manager approves (end date + cost updated) or rejects (notes required).
 */
@Service
public class RentalExtensionService {

    private final RentalExtensionRepository extensionRepository;
    private final RentalRepository rentalRepository;
    private final RentalRequestRepository requestRepository;
    private final RentalAccessGuard accessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;
    private final int maxRentalDays;

    public RentalExtensionService(RentalExtensionRepository extensionRepository,
                                  RentalRepository rentalRepository,
                                  RentalRequestRepository requestRepository,
                                  RentalAccessGuard accessGuard,
                                  AuditLogSender auditLogSender,
                                  NotificationSender notificationSender,
                                  Clock clock,
                                  @Value("${app.rental.max-days}") int maxRentalDays) {
        this.extensionRepository = extensionRepository;
        this.rentalRepository = rentalRepository;
        this.requestRepository = requestRepository;
        this.accessGuard = accessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
        this.maxRentalDays = maxRentalDays;
    }

    /** Newest first. Renters: own rentals; Hospital Managers: own hospital; Inventory Manager / admin: all. */
    @Transactional(readOnly = true)
    public List<ExtensionResponse> listExtensions(String rentalId) {
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental", rentalId));
        if (!accessGuard.canSee(rental.getRenterId(), rental.getHospitalId())) {
            throw new ForbiddenException(RentalConstants.NOT_OWN_RENTAL_MESSAGE);
        }
        List<ExtensionResponse> responses = new ArrayList<>();
        for (RentalExtension extension : extensionRepository.findByRentalIdOrderByCreatedAtDescExtensionIdDesc(rentalId)) {
            responses.add(RentalOperationsMapper.toExtensionResponse(extension));
        }
        return responses;
    }

    @Transactional
    public ExtensionResponse requestExtension(String rentalId, CreateExtensionRequest body) {
        Rental rental = findRentalForUpdate(rentalId);
        accessGuard.checkOwnRenter(rental.getRenterId(), RentalConstants.NOT_OWN_RENTAL_MESSAGE);
        RentalStateChecks.checkRentalStatus(rental, RentalStatus.ACTIVE, "extended");
        if (!extensionRepository.findByRentalIdAndStatus(rentalId, ExtensionStatus.PENDING).isEmpty()) {
            throw new BusinessException(RentalConstants.EXTENSION_PENDING_EXISTS_MESSAGE);
        }
        checkNewEndDate(rental, body);

        RentalExtension extension = buildExtension(rental, body);
        extensionRepository.save(extension);

        auditLogSender.sendAudit(AuditAction.EXTENSION_REQUESTED, RentalConstants.AUDIT_ENTITY_EXTENSION,
                extension.getExtensionId(), rental.getRenterId() + " asked to extend " + rentalId + " to "
                        + extension.getRequestedEndDate() + " (+" + extension.getAddedDays() + " days)");
        notificationSender.sendToHospitalManager(rental.getHospitalId(), AlertSeverity.INFO,
                "Extension requested for rental " + rentalId,
                rental.getFacilityName() + " asks to keep " + rental.getAssetId() + " until "
                        + extension.getRequestedEndDate() + " (+" + extension.getAddedDays() + " days, "
                        + extension.getAddedCost() + ").",
                RentalConstants.LINK_HOSPITAL_RENTAL_HISTORY, extension.getExtensionId());
        return RentalOperationsMapper.toExtensionResponse(extension);
    }

    @Transactional
    public ExtensionResponse decide(String extensionId, RentalDecisionRequest decision) {
        RentalExtension extension = findExtensionForUpdate(extensionId);
        accessGuard.checkOwnHospital(extension.getHospitalId(), RentalConstants.OTHER_HOSPITAL_RENTAL_MESSAGE);
        checkPending(extension);
        String notes = emptyToNull(decision.getNotes());
        boolean approve = Boolean.TRUE.equals(decision.getApprove());
        if (!approve && notes == null) {
            throw new BusinessException(RentalConstants.REJECT_NOTES_REQUIRED_MESSAGE);
        }

        LocalDateTime now = LocalDateTime.now(clock);
        extension.setDecisionNotes(notes);
        extension.setDecidedBy(accessGuard.currentUserId());
        extension.setDecidedAt(now);
        Rental rental = findRentalForUpdate(extension.getRentalId());
        if (approve) {
            applyExtension(rental, extension, now);
        } else {
            extension.setStatus(ExtensionStatus.REJECTED);
        }
        extensionRepository.save(extension);
        sendDecisionMessages(extension, rental, approve);
        return RentalOperationsMapper.toExtensionResponse(extension);
    }

    @Transactional
    public ExtensionResponse cancel(String extensionId) {
        RentalExtension extension = findExtensionForUpdate(extensionId);
        accessGuard.checkOwnRenter(extension.getRenterId(), RentalConstants.NOT_OWN_EXTENSION_MESSAGE);
        checkPending(extension);
        extension.setStatus(ExtensionStatus.CANCELLED);
        extension.setDecidedAt(LocalDateTime.now(clock));
        extensionRepository.save(extension);
        auditLogSender.sendAudit(AuditAction.EXTENSION_CANCELLED, RentalConstants.AUDIT_ENTITY_EXTENSION, extensionId,
                extension.getRenterId() + " cancelled " + extensionId);
        return RentalOperationsMapper.toExtensionResponse(extension);
    }

    /**
     * Used when a return or recall starts: a PENDING extension makes no sense any more.
     * The rental row must already be locked by the caller.
     */
    public void cancelPendingExtensions(String rentalId, String reason) {
        for (RentalExtension extension : extensionRepository.findByRentalIdAndStatus(rentalId, ExtensionStatus.PENDING)) {
            extension.setStatus(ExtensionStatus.CANCELLED);
            extension.setDecisionNotes(reason);
            extension.setDecidedAt(LocalDateTime.now(clock));
            extensionRepository.save(extension);
        }
    }

    /** New end date after the current one, and the whole rental (start .. new end, inclusive) within max days. */
    private void checkNewEndDate(Rental rental, CreateExtensionRequest body) {
        if (!body.getNewEndDate().isAfter(rental.getEndDate())) {
            throw new BusinessException(String.format(RentalConstants.EXTENSION_END_DATE_MESSAGE, rental.getEndDate()));
        }
        long totalDays = ChronoUnit.DAYS.between(rental.getStartDate(), body.getNewEndDate()) + 1;
        if (totalDays > maxRentalDays) {
            throw new BusinessException(String.format(RentalConstants.MAX_DAYS_MESSAGE, maxRentalDays));
        }
    }

    /** Only if the rental did not change since the request: same end date and still ACTIVE. */
    private void applyExtension(Rental rental, RentalExtension extension, LocalDateTime now) {
        boolean rentalUnchanged = rental.getStatus() == RentalStatus.ACTIVE
                && rental.getEndDate().equals(extension.getPreviousEndDate());
        if (!rentalUnchanged) {
            throw new BusinessException(RentalConstants.EXTENSION_RENTAL_CHANGED_MESSAGE);
        }
        extension.setStatus(ExtensionStatus.APPROVED);
        rental.setEndDate(extension.getRequestedEndDate());
        rental.setTotalCost(rental.getTotalCost().add(extension.getAddedCost()));
        // Phase 7: the renter gets a new "ends soon" reminder for the NEW end date.
        rental.setDueReminderSentAt(null);
        rental.setUpdatedAt(now);
        rentalRepository.save(rental);
    }

    private void sendDecisionMessages(RentalExtension extension, Rental rental, boolean approved) {
        String extensionId = extension.getExtensionId();
        if (approved) {
            auditLogSender.sendAudit(AuditAction.EXTENSION_APPROVED, RentalConstants.AUDIT_ENTITY_EXTENSION, extensionId,
                    rental.getHospitalId() + " approved " + extensionId + "; " + rental.getRentalId() + " now ends "
                            + rental.getEndDate());
            notificationSender.sendToRenter(rental.getRenterId(), AlertSeverity.INFO,
                    "Extension approved for rental " + rental.getRentalId(),
                    "Your rental now ends on " + rental.getEndDate() + ". New total: " + rental.getTotalCost() + ".",
                    RentalConstants.LINK_RENTER_RENTALS, extensionId);
            return;
        }
        auditLogSender.sendAudit(AuditAction.EXTENSION_REJECTED, RentalConstants.AUDIT_ENTITY_EXTENSION, extensionId,
                rental.getHospitalId() + " rejected " + extensionId + ": " + extension.getDecisionNotes());
        notificationSender.sendToRenter(rental.getRenterId(), AlertSeverity.WARNING,
                "Extension declined for rental " + rental.getRentalId(),
                "Your extension request was declined: " + extension.getDecisionNotes(),
                RentalConstants.LINK_RENTER_RENTALS, extensionId);
    }

    private RentalExtension buildExtension(Rental rental, CreateExtensionRequest body) {
        int addedDays = (int) ChronoUnit.DAYS.between(rental.getEndDate(), body.getNewEndDate());
        RentalRequest request = requestRepository.findById(rental.getRequestId())
                .orElseThrow(() -> new ResourceNotFoundException("Rental request", rental.getRequestId()));
        BigDecimal addedCost = request.getDailyRate().multiply(BigDecimal.valueOf(addedDays));

        RentalExtension extension = new RentalExtension();
        extension.setExtensionId(String.format(RentalConstants.EXTENSION_ID_FORMAT,
                extensionRepository.getNextExtensionNumber()));
        extension.setRentalId(rental.getRentalId());
        extension.setRenterId(rental.getRenterId());
        extension.setHospitalId(rental.getHospitalId());
        extension.setRequestedEndDate(body.getNewEndDate());
        extension.setPreviousEndDate(rental.getEndDate());
        extension.setAddedDays(addedDays);
        extension.setAddedCost(addedCost);
        extension.setReason(emptyToNull(body.getReason()));
        extension.setStatus(ExtensionStatus.PENDING);
        extension.setRequestedBy(accessGuard.currentUserId());
        extension.setCreatedAt(LocalDateTime.now(clock));
        return extension;
    }

    private void checkPending(RentalExtension extension) {
        if (extension.getStatus() != ExtensionStatus.PENDING) {
            throw new BusinessException(String.format(RentalConstants.EXTENSION_NOT_PENDING_MESSAGE,
                    extension.getExtensionId(), extension.getStatus()));
        }
    }

    private Rental findRentalForUpdate(String rentalId) {
        return rentalRepository.findByIdForUpdate(rentalId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental", rentalId));
    }

    private RentalExtension findExtensionForUpdate(String extensionId) {
        return extensionRepository.findByIdForUpdate(extensionId)
                .orElseThrow(() -> new ResourceNotFoundException("Extension", extensionId));
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
