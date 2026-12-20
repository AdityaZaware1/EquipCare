package com.equipcare.maintenance.dto;

import com.equipcare.maintenance.enums.AutoTicketKind;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * One asset in POST /api/maintenance/internal/auto-tickets.
 * equipmentName and serialNumber are optional extras sent by inventory-service, so the ticket list shows
 * the device without maintenance-service calling inventory back.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AutoTicketItem {

    @NotBlank(message = "assetId is required")
    private String assetId;

    private String hospitalId;

    @NotNull(message = "jobKind is required")
    private AutoTicketKind jobKind;

    private LocalDate dueDate;

    private String reason;

    private String equipmentName;

    private String serialNumber;
}
