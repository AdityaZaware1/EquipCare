package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.RequestDecision;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Body of POST /api/inventory/requests/{requestId}/decision (Inventory Manager). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DecisionRequest {

    @NotNull
    private RequestDecision decision;

    /** Only for ALLOCATE: the chosen asset ids. */
    @Builder.Default
    private List<String> assetIds = new ArrayList<>();

    /** Optional, only for ALLOCATE. Empty = the request's required-by date. */
    private LocalDate expectedDeliveryDate;

    @Size(max = 1000)
    private String notes;
}
