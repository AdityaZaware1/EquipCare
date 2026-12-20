package com.equipcare.rental.dto;

import com.equipcare.rental.enums.ReturnCondition;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/rental/returns/{returnId}/confirm-receipt (owning Hospital Manager). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfirmReceiptRequest {

    @NotNull
    private ReturnCondition condition;

    @Size(max = 1000)
    private String notes;
}
