package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.CostCenter;
import com.equipcare.inventory.enums.ExpenseType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One expense row as JSON. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseResponse {

    private String expenseId;
    private ExpenseType expenseType;
    private CostCenter costCenter;
    private String assetId;
    private String hospitalId;
    private BigDecimal amount;
    private String currency;
    private LocalDate expenseDate;
    private String description;
    private String referenceId;
}
