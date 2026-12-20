package com.equipcare.logistics.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.logistics.constants.LogisticsConstants;
import com.equipcare.logistics.dto.DeliveryResponse;
import com.equipcare.logistics.entity.Delivery;
import com.equipcare.logistics.enums.AuditAction;
import com.equipcare.logistics.enums.DeliveryStage;
import com.equipcare.logistics.repository.DeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Logistics moves a delivery forward: PACKED -> SHIPPED -> IN_TRANSIT -> REACHED_DESTINATION, one step at a time.
 * DELIVERED is never accepted here: it is reached only by verifying the receiver's OTP
 * (fixes prototype bug #17, where a stage button could skip the OTP).
 */
@Service
public class DeliveryStageService {

    private final DeliveryRepository deliveryRepository;
    private final DeliveryResponseAssembler responseAssembler;
    private final AuditLogSender auditLogSender;
    private final Clock clock;

    public DeliveryStageService(DeliveryRepository deliveryRepository,
                                DeliveryResponseAssembler responseAssembler,
                                AuditLogSender auditLogSender,
                                Clock clock) {
        this.deliveryRepository = deliveryRepository;
        this.responseAssembler = responseAssembler;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
    }

    @Transactional
    public DeliveryResponse advanceStage(String deliveryId, DeliveryStage requestedStage) {
        Delivery delivery = findForUpdate(deliveryId);
        DeliveryStage currentStage = delivery.getStage();
        if (currentStage == DeliveryStage.DELIVERED) {
            throw new BusinessException(String.format(LogisticsConstants.DELIVERY_FINISHED_MESSAGE, deliveryId));
        }
        if (requestedStage == DeliveryStage.DELIVERED) {
            throw new BusinessException(LogisticsConstants.DELIVERED_ONLY_BY_OTP_MESSAGE);
        }
        DeliveryStage nextStage = currentStage.next();
        if (requestedStage != nextStage) {
            throw new BusinessException(String.format(LogisticsConstants.NEXT_STAGE_ONLY_MESSAGE, deliveryId,
                    nextStage.getLabel()));
        }

        delivery.setStage(requestedStage);
        delivery.setUpdatedAt(LocalDateTime.now(clock));
        deliveryRepository.save(delivery);
        auditLogSender.sendAudit(AuditAction.DELIVERY_STAGE_UPDATED, LogisticsConstants.AUDIT_ENTITY_DELIVERY,
                deliveryId, deliveryId + ": " + currentStage + " -> " + requestedStage);
        return responseAssembler.toDeliveryResponse(delivery);
    }

    @Transactional
    public DeliveryResponse updateNotes(String deliveryId, String notes) {
        Delivery delivery = findForUpdate(deliveryId);
        delivery.setNotes(notes.trim());
        delivery.setUpdatedAt(LocalDateTime.now(clock));
        deliveryRepository.save(delivery);
        auditLogSender.sendAudit(AuditAction.DELIVERY_NOTES_UPDATED, LogisticsConstants.AUDIT_ENTITY_DELIVERY,
                deliveryId, "Notes updated on " + deliveryId);
        return responseAssembler.toDeliveryResponse(delivery);
    }

    private Delivery findForUpdate(String deliveryId) {
        return deliveryRepository.findByIdForUpdate(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", deliveryId));
    }
}
