package com.equipcare.rental.service;

import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.CreateRecallRequest;
import com.equipcare.rental.dto.RecallResponse;
import com.equipcare.rental.entity.Recall;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.RentalRequest;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.AlertSeverity;
import com.equipcare.rental.enums.AuditAction;
import com.equipcare.rental.enums.LogisticsJobPriority;
import com.equipcare.rental.enums.RentalRequestStatus;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.ReturnType;
import com.equipcare.rental.repository.RecallRepository;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.RentalRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * The owning Hospital Manager calls an ACTIVE rental back early (port of the recall in shared/rental-ui.js):
 * recall + return (HOSPITAL_RECALL, pickup at the delivery address) + pickup job (URGENT for a CRITICAL / HIGH
 * urgency), request status RECALLED, renter notified.
 */
@Service
public class RecallService {

    private final RecallRepository recallRepository;
    private final RentalRepository rentalRepository;
    private final RentalRequestRepository requestRepository;
    private final ReturnStarter returnStarter;
    private final ReturnResponseAssembler responseAssembler;
    private final RentalAccessGuard accessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;
    private final LogisticsJobPriority urgentRecallPriority;
    private final LogisticsJobPriority normalRecallPriority;

    public RecallService(RecallRepository recallRepository,
                         RentalRepository rentalRepository,
                         RentalRequestRepository requestRepository,
                         ReturnStarter returnStarter,
                         ReturnResponseAssembler responseAssembler,
                         RentalAccessGuard accessGuard,
                         AuditLogSender auditLogSender,
                         NotificationSender notificationSender,
                         Clock clock,
                         @Value("${app.rental.recall-urgent-priority}") LogisticsJobPriority urgentRecallPriority,
                         @Value("${app.rental.recall-normal-priority}") LogisticsJobPriority normalRecallPriority) {
        this.recallRepository = recallRepository;
        this.rentalRepository = rentalRepository;
        this.requestRepository = requestRepository;
        this.returnStarter = returnStarter;
        this.responseAssembler = responseAssembler;
        this.accessGuard = accessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
        this.urgentRecallPriority = urgentRecallPriority;
        this.normalRecallPriority = normalRecallPriority;
    }

    @Transactional
    public RecallResponse recall(String rentalId, CreateRecallRequest body) {
        Rental rental = rentalRepository.findByIdForUpdate(rentalId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental", rentalId));
        accessGuard.checkOwnHospital(rental.getHospitalId(), RentalConstants.OTHER_HOSPITAL_RENTAL_MESSAGE);
        RentalStateChecks.checkRentalStatus(rental, RentalStatus.ACTIVE, "recalled");

        LogisticsJobPriority priority = normalRecallPriority;
        if (body.getUrgency().isUrgent()) {
            priority = urgentRecallPriority;
        }
        String reason = body.getReason().trim();
        ReturnRequest returnRequest = returnStarter.startReturn(rental, ReturnType.HOSPITAL_RECALL,
                LocalDate.now(clock), rental.getDeliveryAddress(), reason, priority);
        markRequestRecalled(rental.getRequestId());
        Recall recall = buildRecall(rental, returnRequest, body, reason);
        recallRepository.save(recall);

        auditLogSender.sendAudit(AuditAction.RENTAL_RECALLED, RentalConstants.AUDIT_ENTITY_RENTAL, rentalId,
                rental.getHospitalId() + " recalled " + rentalId + " (" + body.getUrgency() + "): " + reason);
        notificationSender.sendToRenter(rental.getRenterId(), AlertSeverity.URGENT,
                "Rental " + rentalId + " is recalled",
                "The hospital needs " + rental.getAssetId() + " back (" + body.getUrgency() + "): " + reason
                        + ". Logistics will collect it from " + rental.getDeliveryAddress() + ".",
                RentalConstants.LINK_RENTER_RENTALS, recall.getRecallId());
        return responseAssembler.toRecallResponse(recall);
    }

    /** Newest first. Hospital Managers: own hospital; Inventory Manager / admin: all. */
    @Transactional(readOnly = true)
    public List<RecallResponse> listRecalls() {
        List<Recall> recalls;
        if (accessGuard.isHospitalManager()) {
            recalls = recallRepository.findByHospitalIdOrderByRecalledAtDescRecallIdDesc(accessGuard.getOwnHospitalId());
        } else {
            recalls = recallRepository.findAllByOrderByRecalledAtDescRecallIdDesc();
        }
        return responseAssembler.toRecallResponses(recalls);
    }

    private void markRequestRecalled(String requestId) {
        RentalRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental request", requestId));
        request.setStatus(RentalRequestStatus.RECALLED);
        request.setUpdatedAt(LocalDateTime.now(clock));
        requestRepository.save(request);
    }

    private Recall buildRecall(Rental rental, ReturnRequest returnRequest, CreateRecallRequest body, String reason) {
        Recall recall = new Recall();
        recall.setRecallId(String.format(RentalConstants.RECALL_ID_FORMAT, recallRepository.getNextRecallNumber()));
        recall.setRentalId(rental.getRentalId());
        recall.setReturnId(returnRequest.getReturnId());
        recall.setHospitalId(rental.getHospitalId());
        recall.setReason(reason);
        recall.setUrgency(body.getUrgency());
        String notes = body.getNotes();
        if (notes != null && !notes.isBlank()) {
            recall.setNotes(notes.trim());
        }
        recall.setRecalledBy(accessGuard.currentUserId());
        recall.setRecalledAt(LocalDateTime.now(clock));
        return recall;
    }
}
