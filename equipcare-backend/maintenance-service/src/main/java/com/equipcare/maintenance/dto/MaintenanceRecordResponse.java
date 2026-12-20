package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.MaintenanceOutcome;
import com.equipcare.maintenance.enums.MaintenanceType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One maintenance record as JSON. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaintenanceRecordResponse {

    private String maintenanceId;
    private String assetId;
    private String hospitalId;
    private String equipmentName;
    private String serialNumber;
    private MaintenanceType maintenanceType;
    private MaintenanceOutcome outcomeStatus;
    private BigDecimal cost;
    private String notes;
    private String technicianId;
    private String ticketId;
    private LocalDateTime performedAt;
}
