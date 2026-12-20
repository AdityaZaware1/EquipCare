package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.Criticality;
import com.equipcare.inventory.enums.RecordStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Body of POST /api/inventory/reserves and PUT /api/inventory/reserves/{reserveId}. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReserveRequest {

    @NotBlank
    private String hospitalId;

    @NotBlank
    private String categoryId;

    /** Optional. Empty = the rule covers the whole category. */
    private String modelId;

    @NotNull
    @Min(1)
    private Integer minimumQuantity;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer reservePercentage;

    @NotNull
    private Criticality criticality;

    /** Optional. Empty = today. */
    private LocalDate effectiveDate;

    /** Optional. Empty = ACTIVE. */
    private RecordStatus status;
}
