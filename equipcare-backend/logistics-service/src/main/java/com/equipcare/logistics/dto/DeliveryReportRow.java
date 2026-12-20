package com.equipcare.logistics.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One row of the "Export Deliveries CSV" file (GET /api/logistics/reports/deliveries). No OTP data. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryReportRow {

    private String deliveryId;
    private String jobId;
    private String jobTypeLabel;
    private String equipmentName;
    private String driverName;
    private String vehicleNumber;
    private String stageLabel;
    private boolean otpVerified;
    private LocalDateTime dispatchedAt;
    private LocalDateTime deliveredAt;
}
