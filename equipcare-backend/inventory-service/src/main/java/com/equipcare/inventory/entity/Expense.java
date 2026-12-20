package com.equipcare.inventory.entity;

import com.equipcare.inventory.enums.CostCenter;
import com.equipcare.inventory.enums.ExpenseType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Table inventory.expense: money spent. Purchases (ACQUISITION), transport costs and, from Phase 4, maintenance costs.
 */
@Entity
@Table(name = "expense")
@Getter
@Setter
@NoArgsConstructor
public class Expense {

    @Id
    @Column(name = "expense_id")
    private String expenseId;

    @Enumerated(EnumType.STRING)
    @Column(name = "expense_type", nullable = false)
    private ExpenseType expenseType;

    @Enumerated(EnumType.STRING)
    @Column(name = "cost_center", nullable = false)
    private CostCenter costCenter;

    @Column(name = "asset_id")
    private String assetId;

    @Column(name = "hospital_id")
    private String hospitalId;

    /** Filled from Phase 3 for transport costs. */
    @Column(name = "transfer_id")
    private String transferId;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false)
    private String currency;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Column(name = "description")
    private String description;

    /** Phase 4: the maintenance record or ticket this cost belongs to (for example MNT-000004). */
    @Column(name = "reference_id")
    private String referenceId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
