package com.equipcare.maintenance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Body sent to inventory-service: POST /api/inventory/expenses (cost of a maintenance job). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseRequest {

    private String expenseType;
    private String costCenter;
    private String assetId;
    private BigDecimal amount;
    private String description;
    private String referenceId;
}
