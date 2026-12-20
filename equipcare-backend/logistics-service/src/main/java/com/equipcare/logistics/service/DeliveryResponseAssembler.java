package com.equipcare.logistics.service;

import com.equipcare.logistics.dto.DeliveryResponse;
import com.equipcare.logistics.dto.JobResponse;
import com.equipcare.logistics.entity.Delivery;
import com.equipcare.logistics.entity.DeliveryPersonnel;
import com.equipcare.logistics.entity.LogisticsJob;
import com.equipcare.logistics.enums.DeliveryStage;
import com.equipcare.logistics.mapper.DeliveryMapper;
import com.equipcare.logistics.mapper.JobMapper;
import com.equipcare.logistics.repository.DeliveryPersonnelRepository;
import com.equipcare.logistics.repository.DeliveryRepository;
import com.equipcare.logistics.repository.LogisticsJobRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds job and delivery responses for a whole list with few queries: jobs, deliveries and drivers are
 * loaded in one query each (no "one query per row").
 */
@Component
public class DeliveryResponseAssembler {

    private final LogisticsJobRepository jobRepository;
    private final DeliveryRepository deliveryRepository;
    private final DeliveryPersonnelRepository personnelRepository;
    private final int otpMaxAttempts;

    public DeliveryResponseAssembler(LogisticsJobRepository jobRepository,
                                     DeliveryRepository deliveryRepository,
                                     DeliveryPersonnelRepository personnelRepository,
                                     @Value("${app.otp.max-attempts}") int otpMaxAttempts) {
        this.jobRepository = jobRepository;
        this.deliveryRepository = deliveryRepository;
        this.personnelRepository = personnelRepository;
        this.otpMaxAttempts = otpMaxAttempts;
    }

    /** True when the receiver must send a new OTP before the driver may try again. */
    public boolean isOtpLocked(Delivery delivery) {
        return delivery.getStage() != DeliveryStage.DELIVERED && delivery.getOtpFailedAttempts() >= otpMaxAttempts;
    }

    public int attemptsLeft(Delivery delivery) {
        return Math.max(0, otpMaxAttempts - delivery.getOtpFailedAttempts());
    }

    public List<DeliveryResponse> toDeliveryResponses(List<Delivery> deliveries) {
        Set<String> jobIds = new HashSet<>();
        Set<String> personnelIds = new HashSet<>();
        for (Delivery delivery : deliveries) {
            jobIds.add(delivery.getJobId());
            personnelIds.add(delivery.getPersonnelId());
        }
        Map<String, LogisticsJob> jobsById = new HashMap<>();
        for (LogisticsJob job : jobRepository.findAllById(jobIds)) {
            jobsById.put(job.getJobId(), job);
        }
        Map<String, DeliveryPersonnel> driversById = loadDrivers(personnelIds);

        List<DeliveryResponse> responses = new ArrayList<>();
        for (Delivery delivery : deliveries) {
            LogisticsJob job = jobsById.get(delivery.getJobId());
            responses.add(DeliveryMapper.toResponse(delivery, job, driversById.get(delivery.getPersonnelId()),
                    isOtpLocked(delivery)));
        }
        return responses;
    }

    public DeliveryResponse toDeliveryResponse(Delivery delivery) {
        return toDeliveryResponses(List.of(delivery)).get(0);
    }

    public List<JobResponse> toJobResponses(List<LogisticsJob> jobs) {
        Map<String, LogisticsJob> jobsById = new HashMap<>();
        for (LogisticsJob job : jobs) {
            jobsById.put(job.getJobId(), job);
        }
        Map<String, Delivery> deliveriesByJobId = new HashMap<>();
        Set<String> personnelIds = new HashSet<>();
        if (!jobsById.isEmpty()) {
            for (Delivery delivery : deliveryRepository.findByJobIdIn(jobsById.keySet())) {
                deliveriesByJobId.put(delivery.getJobId(), delivery);
                personnelIds.add(delivery.getPersonnelId());
            }
        }
        Map<String, DeliveryPersonnel> driversById = loadDrivers(personnelIds);

        List<JobResponse> responses = new ArrayList<>();
        for (LogisticsJob job : jobs) {
            Delivery delivery = deliveriesByJobId.get(job.getJobId());
            DeliveryResponse deliveryResponse = null;
            if (delivery != null) {
                deliveryResponse = DeliveryMapper.toResponse(delivery, job,
                        driversById.get(delivery.getPersonnelId()), isOtpLocked(delivery));
            }
            responses.add(JobMapper.toResponse(job, deliveryResponse));
        }
        return responses;
    }

    public JobResponse toJobResponse(LogisticsJob job) {
        return toJobResponses(List.of(job)).get(0);
    }

    private Map<String, DeliveryPersonnel> loadDrivers(Set<String> personnelIds) {
        Map<String, DeliveryPersonnel> driversById = new HashMap<>();
        if (personnelIds.isEmpty()) {
            return driversById;
        }
        for (DeliveryPersonnel person : personnelRepository.findAllById(personnelIds)) {
            driversById.put(person.getPersonnelId(), person);
        }
        return driversById;
    }
}
