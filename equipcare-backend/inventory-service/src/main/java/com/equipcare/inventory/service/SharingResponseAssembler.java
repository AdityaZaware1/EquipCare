package com.equipcare.inventory.service;

import com.equipcare.inventory.dto.AllocationResponse;
import com.equipcare.inventory.dto.RequestResponse;
import com.equipcare.inventory.dto.TransferResponse;
import com.equipcare.inventory.entity.Allocation;
import com.equipcare.inventory.entity.EquipmentRequest;
import com.equipcare.inventory.entity.Transfer;
import com.equipcare.inventory.mapper.AllocationMapper;
import com.equipcare.inventory.mapper.RequestMapper;
import com.equipcare.inventory.mapper.TransferMapper;
import com.equipcare.inventory.repository.AllocationRepository;
import com.equipcare.inventory.repository.TransferRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the request / allocation / transfer JSON objects.
 * The mappers only copy fields; this class first loads the related rows they need
 * (a request's allocations, an allocation's transfer).
 */
@Component
public class SharingResponseAssembler {

    private final AllocationRepository allocationRepository;
    private final TransferRepository transferRepository;

    public SharingResponseAssembler(AllocationRepository allocationRepository, TransferRepository transferRepository) {
        this.allocationRepository = allocationRepository;
        this.transferRepository = transferRepository;
    }

    public RequestResponse toRequestResponse(EquipmentRequest request) {
        List<AllocationResponse> allocationResponses = new ArrayList<>();
        for (Allocation allocation : allocationRepository.findByRequestIdOrderByAllocationIdAsc(request.getRequestId())) {
            allocationResponses.add(toAllocationResponse(allocation));
        }
        return RequestMapper.toRequestResponse(request, allocationResponses);
    }

    public AllocationResponse toAllocationResponse(Allocation allocation) {
        Transfer transfer = transferRepository.findByAllocationAllocationId(allocation.getAllocationId()).orElse(null);
        return AllocationMapper.toAllocationResponse(allocation, transfer);
    }

    public TransferResponse toTransferResponse(Transfer transfer) {
        return TransferMapper.toTransferResponse(transfer);
    }

    public List<TransferResponse> toTransferResponses(List<Transfer> transfers) {
        List<TransferResponse> transferResponses = new ArrayList<>();
        for (Transfer transfer : transfers) {
            transferResponses.add(toTransferResponse(transfer));
        }
        return transferResponses;
    }
}
