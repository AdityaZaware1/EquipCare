package com.equipcare.logistics.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.report.ReportMath;
import com.equipcare.logistics.dto.DeliveryReportRow;
import com.equipcare.logistics.dto.DriverPerformanceRow;
import com.equipcare.logistics.dto.LogisticsReportSummaryResponse;
import com.equipcare.logistics.dto.MonthlyDeliveryTrend;
import com.equipcare.logistics.dto.StageDistributionRow;
import com.equipcare.logistics.entity.Delivery;
import com.equipcare.logistics.entity.DeliveryPersonnel;
import com.equipcare.logistics.entity.LogisticsJob;
import com.equipcare.logistics.enums.DeliveryStage;
import com.equipcare.logistics.enums.JobStatus;
import com.equipcare.logistics.enums.JobType;
import com.equipcare.logistics.enums.SupportStatus;
import com.equipcare.logistics.repository.DeliveryPersonnelRepository;
import com.equipcare.logistics.repository.DeliveryRepository;
import com.equipcare.logistics.repository.LogisticsJobRepository;
import com.equipcare.logistics.repository.SupportTicketRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Phase 7: the Logistics Reports page. Every number is computed here from the database
 * (the prototype's chart numbers were hard-coded; ours are not). React only draws them.
 */
@Service
public class LogisticsReportService {

    private static final double MINUTES_PER_HOUR = 60.0;

    private final DeliveryRepository deliveryRepository;
    private final LogisticsJobRepository jobRepository;
    private final DeliveryPersonnelRepository personnelRepository;
    private final SupportTicketRepository ticketRepository;
    private final Clock clock;
    private final int minMonths;
    private final int maxMonths;

    public LogisticsReportService(DeliveryRepository deliveryRepository,
                                  LogisticsJobRepository jobRepository,
                                  DeliveryPersonnelRepository personnelRepository,
                                  SupportTicketRepository ticketRepository,
                                  Clock clock,
                                  @Value("${app.report.min-months}") int minMonths,
                                  @Value("${app.report.max-months}") int maxMonths) {
        this.deliveryRepository = deliveryRepository;
        this.jobRepository = jobRepository;
        this.personnelRepository = personnelRepository;
        this.ticketRepository = ticketRepository;
        this.clock = clock;
        this.minMonths = minMonths;
        this.maxMonths = maxMonths;
    }

    @Transactional(readOnly = true)
    public LogisticsReportSummaryResponse getSummary(int months) {
        if (months < minMonths || months > maxMonths) {
            throw new BusinessException("months must be between " + minMonths + " and " + maxMonths);
        }
        List<Delivery> deliveries = deliveryRepository.findAllByOrderByDispatchedAtDescDeliveryIdDesc();
        List<Delivery> delivered = filterDelivered(deliveries);

        return LogisticsReportSummaryResponse.builder()
                .completionRate(ReportMath.percent(delivered.size(), deliveries.size()))
                .activeInTransit(deliveries.size() - delivered.size())
                .completedHandovers(delivered.size())
                .pendingAssignment(jobRepository.countByStatus(JobStatus.PENDING_ASSIGNMENT))
                .averageDeliveryHours(averageDeliveryHours(delivered))
                .otpFirstTrySuccessRate(ReportMath.percent(countFirstTryOtp(delivered), delivered.size()))
                .openSupportTickets(ticketRepository.countByStatusIn(List.of(SupportStatus.OPEN, SupportStatus.IN_PROGRESS)))
                .monthlyTrend(buildMonthlyTrend(delivered, months))
                .stageDistribution(buildStageDistribution(deliveries))
                .driverPerformance(buildDriverPerformance(deliveries))
                .build();
    }

    /** Rows for the CSV export, newest dispatch first. */
    @Transactional(readOnly = true)
    public List<DeliveryReportRow> getDeliveryRows() {
        Map<String, LogisticsJob> jobsById = loadJobsById();
        Map<String, DeliveryPersonnel> driversById = loadDriversById();
        List<DeliveryReportRow> rows = new ArrayList<>();
        for (Delivery delivery : deliveryRepository.findAllByOrderByDispatchedAtDescDeliveryIdDesc()) {
            LogisticsJob job = jobsById.get(delivery.getJobId());
            DeliveryPersonnel driver = driversById.get(delivery.getPersonnelId());
            DeliveryReportRow row = DeliveryReportRow.builder()
                    .deliveryId(delivery.getDeliveryId())
                    .jobId(delivery.getJobId())
                    .vehicleNumber(delivery.getVehicleNumber())
                    .stageLabel(delivery.getStage().getLabel())
                    .otpVerified(delivery.getOtpVerifiedAt() != null)
                    .dispatchedAt(delivery.getDispatchedAt())
                    .deliveredAt(delivery.getDeliveredAt())
                    .build();
            if (job != null) {
                row.setJobTypeLabel(job.getJobType().getLabel());
                row.setEquipmentName(job.getEquipmentName());
            }
            if (driver != null) {
                row.setDriverName(driver.getFullName());
            }
            rows.add(row);
        }
        return rows;
    }

    private List<Delivery> filterDelivered(List<Delivery> deliveries) {
        List<Delivery> delivered = new ArrayList<>();
        for (Delivery delivery : deliveries) {
            if (delivery.getStage() == DeliveryStage.DELIVERED) {
                delivered.add(delivery);
            }
        }
        return delivered;
    }

    /** Average of dispatched -> delivered, in hours with 1 decimal; null when nothing was delivered yet. */
    private Double averageDeliveryHours(List<Delivery> delivered) {
        long totalMinutes = 0;
        int counted = 0;
        for (Delivery delivery : delivered) {
            if (delivery.getDeliveredAt() != null && delivery.getDispatchedAt() != null) {
                totalMinutes += Duration.between(delivery.getDispatchedAt(), delivery.getDeliveredAt()).toMinutes();
                counted++;
            }
        }
        if (counted == 0) {
            return null;
        }
        return ReportMath.roundToOneDecimal(totalMinutes / MINUTES_PER_HOUR / counted);
    }

    private long countFirstTryOtp(List<Delivery> delivered) {
        long firstTry = 0;
        for (Delivery delivery : delivered) {
            if (delivery.getOtpFailedAttempts() == 0) {
                firstTry++;
            }
        }
        return firstTry;
    }

    /** One entry per month (oldest first), also months with nothing delivered. */
    private List<MonthlyDeliveryTrend> buildMonthlyTrend(List<Delivery> delivered, int months) {
        Map<String, LogisticsJob> jobsById = loadJobsById();
        List<MonthlyDeliveryTrend> trend = new ArrayList<>();
        for (YearMonth month : ReportMath.lastMonths(YearMonth.now(clock), months)) {
            long deliveries = 0;
            long returnPickups = 0;
            for (Delivery delivery : delivered) {
                LogisticsJob job = jobsById.get(delivery.getJobId());
                boolean inMonth = delivery.getDeliveredAt() != null
                        && YearMonth.from(delivery.getDeliveredAt()).equals(month);
                if (!inMonth || job == null) {
                    continue;
                }
                if (job.getJobType() == JobType.RETURN_PICKUP) {
                    returnPickups++;
                } else {
                    deliveries++;
                }
            }
            trend.add(new MonthlyDeliveryTrend(month.toString(), ReportMath.monthLabel(month), deliveries, returnPickups));
        }
        return trend;
    }

    /** Every stage in order, also stages with 0 deliveries. */
    private List<StageDistributionRow> buildStageDistribution(List<Delivery> deliveries) {
        List<StageDistributionRow> rows = new ArrayList<>();
        for (DeliveryStage stage : DeliveryStage.values()) {
            long count = 0;
            for (Delivery delivery : deliveries) {
                if (delivery.getStage() == stage) {
                    count++;
                }
            }
            rows.add(new StageDistributionRow(stage, stage.getLabel(), count,
                    ReportMath.percent(count, deliveries.size())));
        }
        return rows;
    }

    /** Every driver (by id), with finished and unfinished deliveries. */
    private List<DriverPerformanceRow> buildDriverPerformance(List<Delivery> deliveries) {
        List<DriverPerformanceRow> rows = new ArrayList<>();
        for (DeliveryPersonnel driver : personnelRepository.findAllByOrderByPersonnelIdAsc()) {
            long completed = 0;
            long active = 0;
            for (Delivery delivery : deliveries) {
                if (!driver.getPersonnelId().equals(delivery.getPersonnelId())) {
                    continue;
                }
                if (delivery.getStage() == DeliveryStage.DELIVERED) {
                    completed++;
                } else {
                    active++;
                }
            }
            rows.add(new DriverPerformanceRow(driver.getPersonnelId(), driver.getFullName(), completed, active));
        }
        return rows;
    }

    private Map<String, LogisticsJob> loadJobsById() {
        Map<String, LogisticsJob> jobsById = new HashMap<>();
        for (LogisticsJob job : jobRepository.findAll()) {
            jobsById.put(job.getJobId(), job);
        }
        return jobsById;
    }

    private Map<String, DeliveryPersonnel> loadDriversById() {
        Map<String, DeliveryPersonnel> driversById = new HashMap<>();
        for (DeliveryPersonnel driver : personnelRepository.findAll()) {
            driversById.put(driver.getPersonnelId(), driver);
        }
        return driversById;
    }
}
