package com.equipcare.rental.service;

import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.RentalExtension;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.AlertSeverity;
import com.equipcare.rental.enums.AuditAction;
import com.equipcare.rental.enums.ExtensionStatus;
import com.equipcare.rental.enums.LogisticsJobPriority;
import com.equipcare.rental.enums.OverdueRentalOutcome;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.ReturnType;
import com.equipcare.rental.repository.RentalExtensionRepository;
import com.equipcare.rental.repository.RentalRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Phase 7: the work of the RENTAL_DUE_CHECK job for ONE rental, each in its own transaction
 * (so one failing rental - for example logistics-service down - does not undo the others).
 * Every method locks the rental row and checks it again, so running the job twice changes nothing new.
 */
@Service
public class RentalDueProcessor {

    private final RentalRepository rentalRepository;
    private final RentalExtensionRepository extensionRepository;
    private final ReturnStarter returnStarter;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;
    private final LogisticsJobPriority autoReturnPriority;

    public RentalDueProcessor(RentalRepository rentalRepository,
                              RentalExtensionRepository extensionRepository,
                              ReturnStarter returnStarter,
                              AuditLogSender auditLogSender,
                              NotificationSender notificationSender,
                              Clock clock,
                              @Value("${app.rental.auto-return-priority}") LogisticsJobPriority autoReturnPriority) {
        this.rentalRepository = rentalRepository;
        this.extensionRepository = extensionRepository;
        this.returnStarter = returnStarter;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
        this.autoReturnPriority = autoReturnPriority;
    }

    /** "Your rental ends on ...". Returns true when a reminder was sent now. */
    @Transactional
    public boolean sendDueReminder(String rentalId) {
        Rental rental = rentalRepository.findByIdForUpdate(rentalId).orElse(null);
        if (rental == null || rental.getStatus() != RentalStatus.ACTIVE || rental.getDueReminderSentAt() != null) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        rental.setDueReminderSentAt(now);
        rental.setUpdatedAt(now);
        rentalRepository.save(rental);

        notificationSender.sendToRenter(rental.getRenterId(), AlertSeverity.WARNING,
                "Rental " + rentalId + " ends on " + rental.getEndDate(),
                "Your rental " + rentalId + " ends on " + rental.getEndDate()
                        + "; extend or request a return.",
                RentalConstants.LINK_RENTER_RENTALS, rentalId);
        auditLogSender.sendAudit(AuditAction.RENTAL_DUE_REMINDER_SENT, RentalConstants.AUDIT_ENTITY_RENTAL, rentalId,
                "Due-date reminder sent to " + rental.getRenterId() + " (ends " + rental.getEndDate() + ")");
        return true;
    }

    /**
     * An ACTIVE rental past its end date (+ grace days): a pending extension -> tell the Hospital Manager once;
     * otherwise start an AUTO_DUE_DATE return with the existing return logic (ReturnStarter).
     */
    @Transactional
    public OverdueRentalOutcome handleOverdueRental(String rentalId) {
        Rental rental = rentalRepository.findByIdForUpdate(rentalId).orElse(null);
        if (rental == null || rental.getStatus() != RentalStatus.ACTIVE) {
            return OverdueRentalOutcome.NOTHING;
        }
        List<RentalExtension> pendingExtensions =
                extensionRepository.findByRentalIdAndStatus(rentalId, ExtensionStatus.PENDING);
        if (!pendingExtensions.isEmpty()) {
            return alertHospitalAboutPendingExtension(rental, pendingExtensions.get(0));
        }
        startAutomaticReturn(rental);
        return OverdueRentalOutcome.RETURN_STARTED;
    }

    private OverdueRentalOutcome alertHospitalAboutPendingExtension(Rental rental, RentalExtension extension) {
        if (rental.getOverdueAlertSentAt() != null) {
            return OverdueRentalOutcome.NOTHING;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        rental.setOverdueAlertSentAt(now);
        rental.setUpdatedAt(now);
        rentalRepository.save(rental);

        notificationSender.sendToHospitalManager(rental.getHospitalId(), AlertSeverity.URGENT,
                "Decide on extension " + extension.getExtensionId(),
                "Rental " + rental.getRentalId() + " ended on " + rental.getEndDate() + ". Please decide on extension "
                        + extension.getExtensionId() + " for this overdue rental.",
                RentalConstants.LINK_HOSPITAL_RENTAL_HISTORY, extension.getExtensionId());
        return OverdueRentalOutcome.EXTENSION_ALERT_SENT;
    }

    private void startAutomaticReturn(Rental rental) {
        String rentalId = rental.getRentalId();
        String reason = String.format(RentalConstants.AUTO_RETURN_REASON_FORMAT, rental.getEndDate());
        ReturnRequest returnRequest = returnStarter.startReturn(rental, ReturnType.AUTO_DUE_DATE,
                LocalDate.now(clock), rental.getDeliveryAddress(), reason, autoReturnPriority);
        String returnId = returnRequest.getReturnId();

        auditLogSender.sendAudit(AuditAction.AUTO_RETURN_STARTED, RentalConstants.AUDIT_ENTITY_RETURN, returnId,
                "Automatic return " + returnId + " of " + rentalId + " (" + reason + ")");
        notificationSender.sendToRenter(rental.getRenterId(), AlertSeverity.WARNING,
                "Rental " + rentalId + " is being returned",
                reason + ". Logistics will pick up the device at " + rental.getDeliveryAddress() + ".",
                RentalConstants.LINK_RENTER_RENTALS, returnId);
        notificationSender.sendToHospitalManager(rental.getHospitalId(), AlertSeverity.INFO,
                "Automatic return for rental " + rentalId,
                reason + ". " + rental.getAssetId() + " is being picked up from " + rental.getFacilityName()
                        + " and you will receive the handover OTP.",
                RentalConstants.LINK_HOSPITAL_RETURNS, returnId);
    }
}
