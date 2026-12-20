package com.equipcare.maintenance.service;

import com.equipcare.maintenance.dto.MaintenanceSummaryResponse;
import com.equipcare.maintenance.dto.ReadinessSummary;
import com.equipcare.maintenance.dto.SanitizationRecordResponse;
import com.equipcare.maintenance.dto.SanitizationSummaryResponse;
import com.equipcare.maintenance.entity.SanitizationRecord;
import com.equipcare.maintenance.enums.SanitizationRequestStatus;
import com.equipcare.maintenance.enums.TicketStatus;
import com.equipcare.maintenance.mapper.SanitizationMapper;
import com.equipcare.maintenance.repository.CalibrationRecordRepository;
import com.equipcare.maintenance.repository.InspectionRecordRepository;
import com.equipcare.maintenance.repository.MaintenanceRecordRepository;
import com.equipcare.maintenance.repository.MaintenanceTicketRepository;
import com.equipcare.maintenance.repository.SanitizationRecordRepository;
import com.equipcare.maintenance.repository.SanitizationRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * KPI numbers for the maintenance and sanitization dashboards.
 * The readiness counts come from inventory-service; if it is down the dashboard still opens
 * (readiness = null, assetsPending = 0) and a warning is logged.
 */
@Service
public class MaintenanceDashboardService {

    private final MaintenanceTicketRepository ticketRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final CalibrationRecordRepository calibrationRecordRepository;
    private final InspectionRecordRepository inspectionRecordRepository;
    private final SanitizationRequestRepository sanitizationRequestRepository;
    private final SanitizationRecordRepository sanitizationRecordRepository;
    private final InventoryGateway inventoryGateway;
    private final Clock clock;
    private final int recentCertificateLimit;

    public MaintenanceDashboardService(MaintenanceTicketRepository ticketRepository,
                                       MaintenanceRecordRepository maintenanceRecordRepository,
                                       CalibrationRecordRepository calibrationRecordRepository,
                                       InspectionRecordRepository inspectionRecordRepository,
                                       SanitizationRequestRepository sanitizationRequestRepository,
                                       SanitizationRecordRepository sanitizationRecordRepository,
                                       InventoryGateway inventoryGateway,
                                       Clock clock,
                                       @Value("${app.dashboard.recent-certificate-limit}") int recentCertificateLimit) {
        this.ticketRepository = ticketRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.calibrationRecordRepository = calibrationRecordRepository;
        this.inspectionRecordRepository = inspectionRecordRepository;
        this.sanitizationRequestRepository = sanitizationRequestRepository;
        this.sanitizationRecordRepository = sanitizationRecordRepository;
        this.inventoryGateway = inventoryGateway;
        this.clock = clock;
        this.recentCertificateLimit = recentCertificateLimit;
    }

    @Transactional(readOnly = true)
    public MaintenanceSummaryResponse getMaintenanceSummary() {
        LocalDateTime monthStart = startOfThisMonth();
        long recordsThisMonth = maintenanceRecordRepository.countByPerformedAtGreaterThanEqual(monthStart)
                + calibrationRecordRepository.countByPerformedAtGreaterThanEqual(monthStart)
                + inspectionRecordRepository.countByPerformedAtGreaterThanEqual(monthStart);

        return MaintenanceSummaryResponse.builder()
                .openTickets(ticketRepository.countByStatus(TicketStatus.OPEN))
                .inProgressTickets(ticketRepository.countByStatus(TicketStatus.IN_PROGRESS))
                .completedThisMonth(ticketRepository.countByStatusAndCompletedAtGreaterThanEqual(
                        TicketStatus.COMPLETED, monthStart))
                .recordsThisMonth(recordsThisMonth)
                .readiness(inventoryGateway.getReadinessSummaryOrNull())
                .build();
    }

    @Transactional(readOnly = true)
    public SanitizationSummaryResponse getSanitizationSummary() {
        ReadinessSummary readiness = inventoryGateway.getReadinessSummaryOrNull();
        long assetsPending = 0;
        if (readiness != null) {
            assetsPending = readiness.getSanitizationPending();
        }

        List<SanitizationRecordResponse> recentCertificates = new ArrayList<>();
        for (SanitizationRecord record : sanitizationRecordRepository
                .findAllByOrderByPerformedAtDescSanitizationIdDesc(PageRequest.of(0, recentCertificateLimit))) {
            recentCertificates.add(SanitizationMapper.toResponse(record));
        }

        return SanitizationSummaryResponse.builder()
                .pendingRequests(sanitizationRequestRepository.countByStatus(SanitizationRequestStatus.PENDING))
                .assetsPending(assetsPending)
                .certificatesThisMonth(sanitizationRecordRepository.countByPerformedAtGreaterThanEqual(startOfThisMonth()))
                .recentCertificates(recentCertificates)
                .build();
    }

    private LocalDateTime startOfThisMonth() {
        return LocalDate.now(clock).withDayOfMonth(1).atStartOfDay();
    }
}
