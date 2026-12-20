package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.AutoTicketKind;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** One asset that needs an automatic ticket (sent to maintenance-service POST /internal/auto-tickets). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AutoTicketItem {

    private String assetId;
    private String hospitalId;
    private AutoTicketKind jobKind;
    private LocalDate dueDate;
    private String reason;
    private String equipmentName;
    private String serialNumber;
}
