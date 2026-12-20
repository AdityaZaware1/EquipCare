package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.AllocationStatus;
import com.equipcare.inventory.enums.TransferStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

/** An allocation as React sees it. sourceHospitalId null = central warehouse. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllocationResponse {

    private String allocationId;
    private String requestId;
    private String sourceHospitalId;
    private String destinationHospitalId;
    private String modelId;
    private String equipmentName;
    private List<String> assetIds;
    private String allocatedBy;
    private LocalDate allocationDate;
    private LocalDate expectedDeliveryDate;
    private AllocationStatus status;
    private String notes;
    private String transferId;
    private TransferStatus transferStatus;
}
