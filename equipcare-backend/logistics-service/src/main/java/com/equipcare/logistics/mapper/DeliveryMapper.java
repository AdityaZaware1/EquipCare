package com.equipcare.logistics.mapper;

import com.equipcare.logistics.dto.DeliveryResponse;
import com.equipcare.logistics.dto.TimelineStep;
import com.equipcare.logistics.entity.Delivery;
import com.equipcare.logistics.entity.DeliveryPersonnel;
import com.equipcare.logistics.entity.LogisticsJob;
import com.equipcare.logistics.enums.DeliveryStage;

import java.util.ArrayList;
import java.util.List;

/**
 * Converts a delivery into the JSON object (DTO) sent to React.
 * IMPORTANT: the OTP hash is deliberately NOT copied. Nobody outside this service ever sees it.
 */
public final class DeliveryMapper {

    private DeliveryMapper() {
    }

    /**
     * @param driver      may be null if the driver row is missing (the name and phone are then empty)
     * @param otpLocked   true when the receiver must send a new OTP before another try
     */
    public static DeliveryResponse toResponse(Delivery delivery, LogisticsJob job, DeliveryPersonnel driver,
                                              boolean otpLocked) {
        DeliveryResponse response = DeliveryResponse.builder()
                .deliveryId(delivery.getDeliveryId())
                .jobId(delivery.getJobId())
                .personnelId(delivery.getPersonnelId())
                .vehicleNumber(delivery.getVehicleNumber())
                .stage(delivery.getStage())
                .stageNumber(delivery.getStage().getStageNumber())
                .expectedArrivalAt(delivery.getExpectedArrivalAt())
                .otpSentAt(delivery.getOtpSentAt())
                .otpFailedAttempts(delivery.getOtpFailedAttempts())
                .otpLocked(otpLocked)
                .otpVerifiedAt(delivery.getOtpVerifiedAt())
                .notes(delivery.getNotes())
                .dispatchedAt(delivery.getDispatchedAt())
                .deliveredAt(delivery.getDeliveredAt())
                .createdAt(delivery.getCreatedAt())
                .updatedAt(delivery.getUpdatedAt())
                .jobType(job.getJobType())
                .jobStatus(job.getStatus())
                .rentalId(job.getRentalId())
                .returnId(job.getReturnId())
                .assetId(job.getAssetId())
                .hospitalId(job.getHospitalId())
                .renterId(job.getRenterId())
                .equipmentName(job.getEquipmentName())
                .pickupAddress(job.getPickupAddress())
                .dropAddress(job.getDropAddress())
                .timeline(buildTimeline(delivery.getStage()))
                .build();
        if (driver != null) {
            response.setDriverName(driver.getFullName());
            response.setDriverPhone(driver.getPhone());
        }
        return response;
    }

    /** All 5 stages in order; a stage is "done" when the delivery has reached it. */
    private static List<TimelineStep> buildTimeline(DeliveryStage currentStage) {
        List<TimelineStep> timeline = new ArrayList<>();
        for (DeliveryStage stage : DeliveryStage.values()) {
            boolean done = stage.ordinal() <= currentStage.ordinal();
            timeline.add(new TimelineStep(stage, stage.getLabel(), done));
        }
        return timeline;
    }
}
