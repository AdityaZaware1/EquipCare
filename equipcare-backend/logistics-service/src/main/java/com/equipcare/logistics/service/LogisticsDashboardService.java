package com.equipcare.logistics.service;

import com.equipcare.logistics.dto.LogisticsRentalSummaryResponse;
import com.equipcare.logistics.enums.DeliveryStage;
import com.equipcare.logistics.enums.JobStatus;
import com.equipcare.logistics.enums.PersonnelStatus;
import com.equipcare.logistics.repository.DeliveryPersonnelRepository;
import com.equipcare.logistics.repository.DeliveryRepository;
import com.equipcare.logistics.repository.LogisticsJobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** The KPI numbers of the logistics dashboard (rental jobs and deliveries). */
@Service
public class LogisticsDashboardService {

    private final LogisticsJobRepository jobRepository;
    private final DeliveryRepository deliveryRepository;
    private final DeliveryPersonnelRepository personnelRepository;
    private final Clock clock;

    public LogisticsDashboardService(LogisticsJobRepository jobRepository,
                                     DeliveryRepository deliveryRepository,
                                     DeliveryPersonnelRepository personnelRepository,
                                     Clock clock) {
        this.jobRepository = jobRepository;
        this.deliveryRepository = deliveryRepository;
        this.personnelRepository = personnelRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public LogisticsRentalSummaryResponse getRentalSummary() {
        LocalDateTime startOfToday = LocalDate.now(clock).atStartOfDay();
        return LogisticsRentalSummaryResponse.builder()
                .pendingJobs(jobRepository.countByStatus(JobStatus.PENDING_ASSIGNMENT))
                .assignedJobs(jobRepository.countByStatus(JobStatus.ASSIGNED))
                .activeDeliveries(deliveryRepository.countByStageNot(DeliveryStage.DELIVERED))
                .awaitingOtp(deliveryRepository.countByStage(DeliveryStage.REACHED_DESTINATION))
                .completedToday(deliveryRepository.countByDeliveredAtGreaterThanEqual(startOfToday))
                .availableDrivers(personnelRepository.countByStatus(PersonnelStatus.AVAILABLE))
                .build();
    }
}
