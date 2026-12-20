package com.equipcare.maintenance.service;

import com.equipcare.maintenance.constants.MaintenanceConstants;
import com.equipcare.maintenance.dto.SanitizationQueueResponse;
import com.equipcare.maintenance.dto.SanitizationRequestResponse;
import com.equipcare.maintenance.entity.SanitizationRequest;
import com.equipcare.maintenance.enums.SanitizationRequestStatus;
import com.equipcare.maintenance.mapper.SanitizationMapper;
import com.equipcare.maintenance.repository.SanitizationRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * GET /sanitization/queue: what the sanitization team has to clean.
 * assetsPending comes from inventory-service (readiness filter SANITIZATION_PENDING) and is passed through
 * unchanged; openRequests are the PENDING requests stored here.
 */
@Service
public class SanitizationQueueService {

    private final InventoryGateway inventoryGateway;
    private final SanitizationRequestRepository requestRepository;

    public SanitizationQueueService(InventoryGateway inventoryGateway,
                                    SanitizationRequestRepository requestRepository) {
        this.inventoryGateway = inventoryGateway;
        this.requestRepository = requestRepository;
    }

    @Transactional(readOnly = true)
    public SanitizationQueueResponse getQueue() {
        List<Map<String, Object>> assetsPending =
                inventoryGateway.listReadiness(MaintenanceConstants.READINESS_FILTER_SANITIZATION_PENDING);

        List<SanitizationRequestResponse> openRequests = new ArrayList<>();
        for (SanitizationRequest request
                : requestRepository.findByStatusOrderByCreatedAtDescRequestIdDesc(SanitizationRequestStatus.PENDING)) {
            openRequests.add(SanitizationMapper.toResponse(request));
        }
        return SanitizationQueueResponse.builder()
                .assetsPending(assetsPending)
                .openRequests(openRequests)
                .build();
    }
}
