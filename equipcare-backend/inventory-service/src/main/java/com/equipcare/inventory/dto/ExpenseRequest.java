package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.CostCenter;
import com.equipcare.inventory.enums.ExpenseType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Body of POST /api/inventory/expenses (sent by maintenance-service when a repair has a cost). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseRequest {

    @NotNull
    private ExpenseType expenseType;

    @NotNull
    private CostCenter costCenter;

    @NotBlank
    private String assetId;

    @NotNull
    @DecimalMin(value = "0.01", message = "Amount must be more than 0")
    private BigDecimal amount;

    @Size(max = 500)
    private String description;

    @Size(max = 30)
    private String referenceId;
}
