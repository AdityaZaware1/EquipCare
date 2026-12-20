package com.equipcare.inventory.service;

import com.equipcare.inventory.entity.EquipmentRequest;
import com.equipcare.inventory.enums.RequestStatus;
import com.equipcare.inventory.repository.EquipmentRequestRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Keeps a request's "fulfilled quantity" and status correct when units are allocated
 * or when an allocation is undone (cancelled, lost, rejected on receipt).
 */
@Component
public class RequestProgressUpdater {

    private final EquipmentRequestRepository requestRepository;
    private final Clock clock;

    public RequestProgressUpdater(EquipmentRequestRepository requestRepository, Clock clock) {
        this.requestRepository = requestRepository;
        this.clock = clock;
    }

    /** Units were allocated: APPROVED when nothing is left, otherwise PARTIALLY_APPROVED. */
    public void addAllocatedUnits(EquipmentRequest request, int unitCount) {
        request.setFulfilledQuantity(request.getFulfilledQuantity() + unitCount);
        if (request.getRemainingQuantity() == 0) {
            request.setStatus(RequestStatus.APPROVED);
        } else {
            request.setStatus(RequestStatus.PARTIALLY_APPROVED);
        }
        request.setUpdatedAt(LocalDateTime.now(clock));
        requestRepository.save(request);
    }

    /**
     * Units will NOT arrive after all: fulfilled goes down again, so the Inventory Manager
     * can allocate other units. Status: PARTIALLY_APPROVED if some are still allocated, else PENDING.
     * A request that was rejected or cancelled in the meantime keeps that status.
     */
    public void removeAllocatedUnits(String requestId, int unitCount) {
        EquipmentRequest request = requestRepository.findById(requestId).orElse(null);
        if (request == null) {
            return;
        }

        int newFulfilled = Math.max(0, request.getFulfilledQuantity() - unitCount);
        request.setFulfilledQuantity(newFulfilled);

        boolean wasApproved = request.getStatus() == RequestStatus.APPROVED
                || request.getStatus() == RequestStatus.PARTIALLY_APPROVED;
        if (wasApproved && newFulfilled > 0) {
            request.setStatus(RequestStatus.PARTIALLY_APPROVED);
        } else if (wasApproved) {
            request.setStatus(RequestStatus.PENDING);
        }
        request.setUpdatedAt(LocalDateTime.now(clock));
        requestRepository.save(request);
    }
}
