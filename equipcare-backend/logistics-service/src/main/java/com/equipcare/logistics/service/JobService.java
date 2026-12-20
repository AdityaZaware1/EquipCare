package com.equipcare.logistics.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.logistics.constants.LogisticsConstants;
import com.equipcare.logistics.dto.CreateJobRequest;
import com.equipcare.logistics.dto.JobResponse;
import com.equipcare.logistics.entity.LogisticsJob;
import com.equipcare.logistics.enums.AlertSeverity;
import com.equipcare.logistics.enums.AuditAction;
import com.equipcare.logistics.enums.JobStatus;
import com.equipcare.logistics.enums.JobType;
import com.equipcare.logistics.repository.LogisticsJobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Logistics jobs: created by rental-service (approval, return request, recall), listed by the logistics team.
 * Assigning a driver lives in AssignmentService.
 */
@Service
public class JobService {

    private final LogisticsJobRepository jobRepository;
    private final DeliveryResponseAssembler responseAssembler;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;

    public JobService(LogisticsJobRepository jobRepository,
                      DeliveryResponseAssembler responseAssembler,
                      AuditLogSender auditLogSender,
                      NotificationSender notificationSender,
                      Clock clock) {
        this.jobRepository = jobRepository;
        this.responseAssembler = responseAssembler;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
    }

    /**
     * Creates a job PENDING_ASSIGNMENT and tells the logistics team.
     * Safe to call twice: if the same rental already has an open job of the same type (and return),
     * that job is returned instead of a second one.
     */
    @Transactional
    public JobResponse createJob(CreateJobRequest request) {
        checkRequiredFields(request);
        LogisticsJob existingJob = findOpenJob(request);
        if (existingJob != null) {
            return responseAssembler.toJobResponse(existingJob);
        }

        LogisticsJob job = buildJob(request);
        jobRepository.save(job);

        auditLogSender.sendAudit(AuditAction.LOGISTICS_JOB_CREATED, LogisticsConstants.AUDIT_ENTITY_JOB, job.getJobId(),
                job.getJobType() + " job " + job.getJobId() + " for rental " + job.getRentalId()
                        + " (" + job.getAssetId() + ", priority " + job.getPriority() + ")");
        notificationSender.sendToRoles(List.of(RoleConstants.LOGISTICS), severityFor(job),
                newJobTitle(job),
                "Rental " + job.getRentalId() + ": " + job.getEquipmentName() + " (" + job.getAssetId() + ") from "
                        + job.getPickupAddress() + " to "
                        + job.getDropAddress() + ". Expected " + job.getExpectedDate() + ".",
                LogisticsConstants.LINK_LOGISTICS_JOBS, job.getJobId());
        return responseAssembler.toJobResponse(job);
    }

    /** Newest first; status and type are optional filters. */
    @Transactional(readOnly = true)
    public List<JobResponse> listJobs(JobStatus status, JobType type) {
        List<LogisticsJob> matchingJobs = new ArrayList<>();
        for (LogisticsJob job : jobRepository.findAllByOrderByCreatedAtDescJobIdDesc()) {
            boolean statusMatches = status == null || job.getStatus() == status;
            boolean typeMatches = type == null || job.getJobType() == type;
            if (statusMatches && typeMatches) {
                matchingJobs.add(job);
            }
        }
        return responseAssembler.toJobResponses(matchingJobs);
    }

    @Transactional(readOnly = true)
    public JobResponse getJob(String jobId) {
        return responseAssembler.toJobResponse(findJob(jobId));
    }

    public LogisticsJob findJob(String jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Logistics job", jobId));
    }

    private void checkRequiredFields(CreateJobRequest request) {
        if (request.getJobType() == JobType.RENTAL_DELIVERY && isBlank(request.getReceiverUserId())) {
            throw new BusinessException(LogisticsConstants.RECEIVER_REQUIRED_MESSAGE);
        }
        if (request.getJobType() == JobType.RETURN_PICKUP && isBlank(request.getReturnId())) {
            throw new BusinessException(LogisticsConstants.RETURN_ID_REQUIRED_MESSAGE);
        }
    }

    private LogisticsJob findOpenJob(CreateJobRequest request) {
        List<LogisticsJob> openJobs = jobRepository.findByRentalIdAndJobTypeAndStatusNot(
                request.getRentalId(), request.getJobType(), JobStatus.CANCELLED);
        for (LogisticsJob job : openJobs) {
            boolean sameReturn = request.getJobType() == JobType.RENTAL_DELIVERY
                    || request.getReturnId().equals(job.getReturnId());
            if (sameReturn) {
                return job;
            }
        }
        return null;
    }

    private LogisticsJob buildJob(CreateJobRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);
        LogisticsJob job = new LogisticsJob();
        job.setJobId(String.format(LogisticsConstants.JOB_ID_FORMAT, jobRepository.getNextJobNumber()));
        job.setJobType(request.getJobType());
        job.setPriority(request.getPriority());
        job.setStatus(JobStatus.PENDING_ASSIGNMENT);
        job.setRentalId(request.getRentalId().trim());
        job.setRentalRequestId(emptyToNull(request.getRentalRequestId()));
        job.setReturnId(emptyToNull(request.getReturnId()));
        job.setCatalogItemId(emptyToNull(request.getCatalogItemId()));
        job.setAssetId(request.getAssetId().trim());
        job.setEquipmentName(emptyToNull(request.getEquipmentName()));
        job.setHospitalId(emptyToNull(request.getHospitalId()));
        job.setRenterId(request.getRenterId().trim());
        job.setReceiverUserId(emptyToNull(request.getReceiverUserId()));
        job.setPickupAddress(emptyToNull(request.getPickupAddress()));
        job.setDropAddress(emptyToNull(request.getDropAddress()));
        job.setExpectedDate(request.getExpectedDate());
        job.setNotes(emptyToNull(request.getNotes()));
        job.setCreatedAt(now);
        job.setUpdatedAt(now);
        return job;
    }

    private String newJobTitle(LogisticsJob job) {
        if (job.getJobType() == JobType.RENTAL_DELIVERY) {
            return "New rental delivery (" + job.getJobId() + ")";
        }
        return "New return pickup (" + job.getJobId() + ", " + job.getPriority() + ")";
    }

    private AlertSeverity severityFor(LogisticsJob job) {
        switch (job.getPriority()) {
            case URGENT:
                return AlertSeverity.URGENT;
            case HIGH:
                return AlertSeverity.WARNING;
            default:
                return AlertSeverity.INFO;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String emptyToNull(String value) {
        if (isBlank(value)) {
            return null;
        }
        return value.trim();
    }
}
