package com.equipcare.logistics.mapper;

import com.equipcare.logistics.dto.DeliveryResponse;
import com.equipcare.logistics.dto.JobResponse;
import com.equipcare.logistics.entity.LogisticsJob;

/** Converts a logistics job into the JSON object (DTO) sent to React. */
public final class JobMapper {

    private JobMapper() {
    }

    /** @param delivery the job's delivery summary, or null while no driver is assigned */
    public static JobResponse toResponse(LogisticsJob job, DeliveryResponse delivery) {
        return JobResponse.builder()
                .jobId(job.getJobId())
                .jobType(job.getJobType())
                .priority(job.getPriority())
                .status(job.getStatus())
                .rentalId(job.getRentalId())
                .rentalRequestId(job.getRentalRequestId())
                .returnId(job.getReturnId())
                .catalogItemId(job.getCatalogItemId())
                .assetId(job.getAssetId())
                .equipmentName(job.getEquipmentName())
                .hospitalId(job.getHospitalId())
                .renterId(job.getRenterId())
                .receiverUserId(job.getReceiverUserId())
                .pickupAddress(job.getPickupAddress())
                .dropAddress(job.getDropAddress())
                .expectedDate(job.getExpectedDate())
                .notes(job.getNotes())
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .delivery(delivery)
                .build();
    }
}
