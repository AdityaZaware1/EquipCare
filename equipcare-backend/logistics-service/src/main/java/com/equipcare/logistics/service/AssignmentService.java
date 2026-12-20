package com.equipcare.logistics.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.logistics.constants.LogisticsConstants;
import com.equipcare.logistics.dto.AssignJobRequest;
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

/**
 * Logistics assigns a driver to a PENDING_ASSIGNMENT job (port of assignLogisticsDispatch in shared/rental-ui.js).
 *
 * One transaction: delivery created at stage PACKED, driver BUSY, job ASSIGNED, new OTP (hash only),
 * then rental-service is told "dispatched". If rental-service refuses or is down, everything is rolled back.
 * The OTP notification is sent LAST, so the receiver never gets an OTP for an assignment that failed.
 */
@Service
public class AssignmentService {

    private final LogisticsJobRepository jobRepository;
    private final DeliveryRepository deliveryRepository;
    private final DeliveryPersonnelRepository personnelRepository;
    private final OtpService otpService;
    private final RentalGateway rentalGateway;
    private final DeliveryResponseAssembler responseAssembler;
    private final AuditLogSender auditLogSender;
    private final Clock clock;

    public AssignmentService(LogisticsJobRepository jobRepository,
                             DeliveryRepository deliveryRepository,
                             DeliveryPersonnelRepository personnelRepository,
                             OtpService otpService,
                             RentalGateway rentalGateway,
                             DeliveryResponseAssembler responseAssembler,
                             AuditLogSender auditLogSender,
                             Clock clock) {
        this.jobRepository = jobRepository;
        this.deliveryRepository = deliveryRepository;
        this.personnelRepository = personnelRepository;
        this.otpService = otpService;
        this.rentalGateway = rentalGateway;
        this.responseAssembler = responseAssembler;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
    }

    @Transactional
    public DeliveryResponse assign(String jobId, AssignJobRequest request) {
        LogisticsJob job = jobRepository.findByIdForUpdate(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Logistics job", jobId));
        if (job.getStatus() != JobStatus.PENDING_ASSIGNMENT) {
            throw new BusinessException(String.format(LogisticsConstants.JOB_NOT_PENDING_MESSAGE, jobId, job.getStatus()));
        }
        DeliveryPersonnel driver = findAvailableDriver(request.getPersonnelId());

        LocalDateTime now = LocalDateTime.now(clock);
        Delivery delivery = buildDelivery(job, driver, request, now);
        String plainOtp = otpService.applyNewOtp(delivery);
        deliveryRepository.saveAndFlush(delivery);

        driver.setStatus(PersonnelStatus.BUSY);
        driver.setCurrentJobId(jobId);
        driver.setUpdatedAt(now);
        personnelRepository.saveAndFlush(driver);

        job.setStatus(JobStatus.ASSIGNED);
        job.setUpdatedAt(now);
        jobRepository.saveAndFlush(job);

        // Our own database work is done (and flushed) BEFORE we change anything in rental-service.
        rentalGateway.notifyDispatched(job);

        otpService.sendOtpToReceiver(job, delivery, plainOtp);
        auditLogSender.sendAudit(AuditAction.LOGISTICS_JOB_ASSIGNED, LogisticsConstants.AUDIT_ENTITY_JOB, jobId,
                driver.getFullName() + " (" + driver.getPersonnelId() + ", " + delivery.getVehicleNumber()
                        + ") assigned to " + jobId + "; delivery " + delivery.getDeliveryId());
        return responseAssembler.toDeliveryResponse(delivery);
    }

    /** The driver row is locked, so two jobs can never get the same driver at the same moment. */
    private DeliveryPersonnel findAvailableDriver(String personnelId) {
        DeliveryPersonnel driver = personnelRepository.findByIdForUpdate(personnelId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", personnelId));
        if (driver.getStatus() != PersonnelStatus.AVAILABLE) {
            throw new BusinessException(String.format(LogisticsConstants.DRIVER_NOT_AVAILABLE_MESSAGE,
                    driver.getFullName(), driver.getStatus()));
        }
        return driver;
    }

    private Delivery buildDelivery(LogisticsJob job, DeliveryPersonnel driver, AssignJobRequest request,
                                   LocalDateTime now) {
        Delivery delivery = new Delivery();
        delivery.setDeliveryId(String.format(LogisticsConstants.DELIVERY_ID_FORMAT,
                deliveryRepository.getNextDeliveryNumber()));
        delivery.setJobId(job.getJobId());
        delivery.setPersonnelId(driver.getPersonnelId());
        delivery.setVehicleNumber(chooseVehicle(request.getVehicleNumber(), driver));
        delivery.setStage(DeliveryStage.PACKED);
        delivery.setExpectedArrivalAt(request.getExpectedArrivalAt());
        delivery.setNotes(emptyToNull(request.getNotes()));
        delivery.setDispatchedAt(now);
        delivery.setCreatedAt(now);
        delivery.setUpdatedAt(now);
        return delivery;
    }

    /** The vehicle typed in the form, or the driver's own vehicle when it was left empty. */
    private String chooseVehicle(String requestedVehicle, DeliveryPersonnel driver) {
        String cleanVehicle = emptyToNull(requestedVehicle);
        if (cleanVehicle == null) {
            return driver.getVehicleNumber();
        }
        return cleanVehicle;
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
