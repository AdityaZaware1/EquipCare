package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.AssetEventType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One line of an asset's history, as React sees it. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssetHistoryResponse {

    private String historyId;
    private String assetId;
    private AssetEventType eventType;
    private String fromHospitalId;
    private String toHospitalId;
    private String referenceId;
    private String notes;
    private String performedBy;
    private LocalDateTime eventAt;
}
