package com.equipcare.logistics.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.logistics.constants.LogisticsConstants;
import com.equipcare.logistics.dto.OtpSentResponse;
import com.equipcare.logistics.entity.Delivery;
import com.equipcare.logistics.entity.LogisticsJob;
import com.equipcare.logistics.enums.AlertSeverity;
import com.equipcare.logistics.enums.AuditAction;
import com.equipcare.logistics.enums.DeliveryStage;
import com.equipcare.logistics.enums.JobType;
import com.equipcare.logistics.repository.DeliveryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;

/**
 * The handover OTP (fixes prototype bug #17: the OTP was shown to logistics).
 *
 *   - A random OTP is made with SecureRandom; only its BCrypt hash is saved.
 *   - The plain OTP goes ONLY to the receiver, in a bell notification
 *     (renter for a delivery, owning Hospital Manager for a return pickup).
 *   - It is never returned in a response and never written to a log or the audit trail.
 *   - After app.otp.max-attempts wrong tries the delivery is locked until the receiver asks for a new OTP.
 */
@Service
public class OtpService {

    private final DeliveryRepository deliveryRepository;
    private final JobService jobService;
    private final LogisticsAccessGuard accessGuard;
    private final DeliveryResponseAssembler responseAssembler;
    private final NotificationSender notificationSender;
    private final AuditLogSender auditLogSender;
    private final PasswordEncoder otpHashEncoder;
    private final SecureRandom otpRandom;
    private final Clock clock;
    private final int otpLength;

    public OtpService(DeliveryRepository deliveryRepository,
                      JobService jobService,
                      LogisticsAccessGuard accessGuard,
                      DeliveryResponseAssembler responseAssembler,
                      NotificationSender notificationSender,
                      AuditLogSender auditLogSender,
                      PasswordEncoder otpHashEncoder,
                      SecureRandom otpRandom,
                      Clock clock,
                      @Value("${app.otp.length}") int otpLength) {
        this.deliveryRepository = deliveryRepository;
        this.jobService = jobService;
        this.accessGuard = accessGuard;
        this.responseAssembler = responseAssembler;
        this.notificationSender = notificationSender;
        this.auditLogSender = auditLogSender;
        this.otpHashEncoder = otpHashEncoder;
        this.otpRandom = otpRandom;
        this.clock = clock;
        this.otpLength = otpLength;
    }

    /**
     * Makes a new OTP, stores its hash on the delivery (not saved here) and resets the wrong-try counter.
     * Returns the plain OTP so the caller can send it with sendOtpToReceiver once everything else worked.
     */
    public String applyNewOtp(Delivery delivery) {
        String plainOtp = generateOtp();
        delivery.setOtpHash(otpHashEncoder.encode(plainOtp));
        delivery.setOtpSentAt(LocalDateTime.now(clock));
        delivery.setOtpFailedAttempts(0);
        return plainOtp;
    }

    /** The ONLY place the plain OTP leaves this service: a notification to the receiver. */
    public void sendOtpToReceiver(LogisticsJob job, Delivery delivery, String plainOtp) {
        String message = "Handover OTP: " + plainOtp + ". Share it with the driver only when "
                + job.getEquipmentName() + " (" + job.getAssetId() + ") is handed to you. Delivery "
                + delivery.getDeliveryId() + ", vehicle " + delivery.getVehicleNumber() + ".";
        if (job.getJobType() == JobType.RENTAL_DELIVERY) {
            notificationSender.sendToRenter(job.getReceiverUserId(), AlertSeverity.INFO,
                    "Delivery OTP for rental " + job.getRentalId(), message,
                    LogisticsConstants.LINK_RENTER_RENTALS, delivery.getDeliveryId());
        } else {
            notificationSender.sendToHospitalManager(job.getHospitalId(), AlertSeverity.INFO,
                    "Return pickup OTP for rental " + job.getRentalId(), message,
                    LogisticsConstants.LINK_HOSPITAL_RETURNS, delivery.getDeliveryId());
        }
    }

    /**
     * Checks the OTP the driver typed. Runs in its OWN transaction, so a wrong try is counted (saved) even
     * though the caller then answers 400. Returns true when the OTP is right.
     */
    @Transactional
    public boolean checkOtpAndCountWrongTries(String deliveryId, String typedOtp) {
        Delivery delivery = findForUpdate(deliveryId);
        if (delivery.getStage() == DeliveryStage.DELIVERED) {
            throw new BusinessException(String.format(LogisticsConstants.DELIVERY_FINISHED_MESSAGE, deliveryId));
        }
        if (delivery.getStage() != DeliveryStage.REACHED_DESTINATION) {
            throw new BusinessException(LogisticsConstants.REACH_DESTINATION_FIRST_MESSAGE);
        }
        if (responseAssembler.isOtpLocked(delivery) || delivery.getOtpHash() == null) {
            throw new BusinessException(LogisticsConstants.OTP_LOCKED_MESSAGE);
        }
        if (otpHashEncoder.matches(typedOtp.trim(), delivery.getOtpHash())) {
            return true;
        }

        delivery.setOtpFailedAttempts(delivery.getOtpFailedAttempts() + 1);
        delivery.setUpdatedAt(LocalDateTime.now(clock));
        deliveryRepository.save(delivery);
        auditLogSender.sendAudit(AuditAction.DELIVERY_OTP_FAILED, LogisticsConstants.AUDIT_ENTITY_DELIVERY, deliveryId,
                "Wrong OTP for " + deliveryId + " (try " + delivery.getOtpFailedAttempts() + ")");
        return false;
    }

    /** How many tries are left after a wrong OTP (read in a fresh query after the counter was saved). */
    @Transactional(readOnly = true)
    public int attemptsLeft(String deliveryId) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", deliveryId));
        return responseAssembler.attemptsLeft(delivery);
    }

    /** The receiver asks for a new OTP: the old one stops working and the wrong-try counter is reset. */
    @Transactional
    public OtpSentResponse resendOtp(String deliveryId) {
        Delivery delivery = findForUpdate(deliveryId);
        LogisticsJob job = jobService.findJob(delivery.getJobId());
        accessGuard.checkIsReceiver(job);
        if (delivery.getStage() == DeliveryStage.DELIVERED) {
            throw new BusinessException(String.format(LogisticsConstants.DELIVERY_FINISHED_MESSAGE, deliveryId));
        }

        String plainOtp = applyNewOtp(delivery);
        delivery.setUpdatedAt(LocalDateTime.now(clock));
        deliveryRepository.save(delivery);
        sendOtpToReceiver(job, delivery, plainOtp);
        auditLogSender.sendAudit(AuditAction.DELIVERY_OTP_RESENT, LogisticsConstants.AUDIT_ENTITY_DELIVERY, deliveryId,
                accessGuard.currentUserId() + " asked for a new OTP for " + deliveryId);
        return new OtpSentResponse(delivery.getOtpSentAt());
    }

    /** A random number with exactly otpLength digits (leading zeros kept, for example 004219). */
    private String generateOtp() {
        int upperBound = 1;
        for (int digit = 0; digit < otpLength; digit++) {
            upperBound = upperBound * 10;
        }
        int number = otpRandom.nextInt(upperBound);
        String format = "%0" + otpLength + "d";
        return String.format(format, number);
    }

    private Delivery findForUpdate(String deliveryId) {
        return deliveryRepository.findByIdForUpdate(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", deliveryId));
    }
}
