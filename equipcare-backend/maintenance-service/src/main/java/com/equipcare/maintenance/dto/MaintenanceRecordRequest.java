package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.MaintenanceOutcome;
import com.equipcare.maintenance.enums.MaintenanceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Body of POST /api/maintenance/assets/{assetId}/maintenance. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaintenanceRecordRequest {

    @NotNull
    private MaintenanceType maintenanceType;

    @NotNull
    private MaintenanceOutcome outcomeStatus;

    /** Optional, 0 or more. A cost above 0 is also recorded as an expense in inventory-service. */
    @DecimalMin(value = "0", message = "Cost cannot be negative")
    private BigDecimal cost;

    @Size(max = 1000)
    private String notes;

    /** Optional: the ticket this job belongs to. */
    private String ticketId;
}
