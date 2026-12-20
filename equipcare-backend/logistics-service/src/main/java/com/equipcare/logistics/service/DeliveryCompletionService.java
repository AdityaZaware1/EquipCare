package com.equipcare.logistics.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.logistics.constants.LogisticsConstants;
import com.equipcare.logistics.dto.DeliveryResponse;
import com.equipcare.logistics.entity.Delivery;
import com.equipcare.logistics.entity.DeliveryPersonnel;
import com.equipcare.logistics.entity.LogisticsJob;
import com.equipcare.logistics.enums.AuditAction;
import com.equipcare.logistics.enums.DeliveryStage;
import com.equipcare.logistics.enums.JobStatus;
import com.equipcare.logistics.enums.PersonnelStatus;
import com.equipcare.logistics.repository.DeliveryPersonnelRepository;
import com.equipcare.logistics.repository.DeliveryRepository;
import com.equipcare.logistics.repository.LogisticsJobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Finishes a delivery after the receiver's OTP was verified: stage DELIVERED, job COMPLETED, driver AVAILABLE,
 * and rental-service is told (delivery -> "delivered", return pickup -> "arrived").
 * If rental-service refuses or is down, everything is rolled back (the OTP stays valid, logistics can retry).
 */
@Service
public class DeliveryCompletionService {

    private final DeliveryRepository deliveryRepository;
    private final LogisticsJobRepository jobRepository;
    private final DeliveryPersonnelRepository personnelRepository;
    private final RentalGateway rentalGateway;
    private final DeliveryResponseAssembler responseAssembler;
    private final AuditLogSender auditLogSender;
    private final Clock clock;

    public DeliveryCompletionService(DeliveryRepository deliveryRepository,
                                     LogisticsJobRepository jobRepository,
                                     DeliveryPersonnelRepository personnelRepository,
                                     RentalGateway rentalGateway,
                                     DeliveryResponseAssembler responseAssembler,
                                     AuditLogSender auditLogSender,
                                     Clock clock) {
        this.deliveryRepository = deliveryRepository;
        this.jobRepository = jobRepository;
        this.personnelRepository = personnelRepository;
        this.rentalGateway = rentalGateway;
        this.responseAssembler = responseAssembler;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
    }

    @Transactional
    public DeliveryResponse completeDelivery(String deliveryId) {
        Delivery delivery = deliveryRepository.findByIdForUpdate(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", deliveryId));
        // Checked again under the row lock: two correct OTPs at the same moment finish the delivery only once.
        if (delivery.getStage() != DeliveryStage.REACHED_DESTINATION) {
            throw new BusinessException(String.format(LogisticsConstants.DELIVERY_FINISHED_MESSAGE, deliveryId));
        }
        LogisticsJob job = jobRepository.findByIdForUpdate(delivery.getJobId())
                .orElseThrow(() -> new ResourceNotFoundException("Logistics job", delivery.getJobId()));

        LocalDateTime now = LocalDateTime.now(clock);
        delivery.setStage(DeliveryStage.DELIVERED);
        delivery.setOtpVerifiedAt(now);
        delivery.setDeliveredAt(now);
        delivery.setOtpHash(null);
        delivery.setUpdatedAt(now);
        deliveryRepository.saveAndFlush(delivery);

        job.setStatus(JobStatus.COMPLETED);
        job.setUpdatedAt(now);
        jobRepository.saveAndFlush(job);
        freeDriver(delivery.getPersonnelId(), now);

        rentalGateway.notifyHandoverDone(job);

        auditLogSender.sendAudit(AuditAction.DELIVERY_COMPLETED, LogisticsConstants.AUDIT_ENTITY_DELIVERY, deliveryId,
                deliveryId + " delivered (OTP verified), " + job.getJobType() + " " + job.getJobId()
                        + " for rental " + job.getRentalId());
        return responseAssembler.toDeliveryResponse(delivery);
    }

    private void freeDriver(String personnelId, LocalDateTime now) {
        Optional<DeliveryPersonnel> driver = personnelRepository.findByIdForUpdate(personnelId);
        if (driver.isEmpty()) {
            return;
        }
        DeliveryPersonnel person = driver.get();
        person.setStatus(PersonnelStatus.AVAILABLE);
        person.setCurrentJobId(null);
        person.setUpdatedAt(now);
        personnelRepository.saveAndFlush(person);
    }
}
