package com.equipcare.inventory.service;

import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.ExpenseRequest;
import com.equipcare.inventory.dto.ExpenseResponse;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.Expense;
import com.equipcare.inventory.enums.AuditAction;
import com.equipcare.inventory.repository.ExpenseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * POST /api/inventory/expenses: maintenance-service records the cost of a repair here,
 * because inventory-service owns the expense table (one place for all money spent on equipment).
 */
@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final AssetQueryService assetQueryService;
    private final AuditLogSender auditLogSender;
    private final Clock clock;
    private final String currency;

    public ExpenseService(ExpenseRepository expenseRepository,
                          AssetQueryService assetQueryService,
                          AuditLogSender auditLogSender,
                          Clock clock,
                          @Value("${app.currency}") String currency) {
        this.expenseRepository = expenseRepository;
        this.assetQueryService = assetQueryService;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
        this.currency = currency;
    }

    @Transactional
    public ExpenseResponse recordExpense(ExpenseRequest request) {
        EquipmentAsset asset = assetQueryService.findAsset(request.getAssetId());

        Expense expense = new Expense();
        expense.setExpenseId(String.format(InventoryConstants.EXPENSE_ID_FORMAT,
                expenseRepository.getNextExpenseNumber()));
        expense.setExpenseType(request.getExpenseType());
        expense.setCostCenter(request.getCostCenter());
        expense.setAssetId(asset.getAssetId());
        expense.setHospitalId(asset.getCurrentHospitalId());
        expense.setAmount(request.getAmount());
        expense.setCurrency(currency);
        expense.setExpenseDate(LocalDate.now(clock));
        expense.setDescription(request.getDescription());
        expense.setReferenceId(request.getReferenceId());
        expense.setCreatedAt(LocalDateTime.now(clock));
        expenseRepository.save(expense);

        auditLogSender.sendAudit(AuditAction.MAINTENANCE_EXPENSE_RECORDED, InventoryConstants.AUDIT_ENTITY_EXPENSE,
                expense.getExpenseId(), request.getExpenseType() + " expense " + currency + " " + request.getAmount()
                        + " on " + asset.getAssetId());
        return toResponse(expense);
    }

    private ExpenseResponse toResponse(Expense expense) {
        return ExpenseResponse.builder()
                .expenseId(expense.getExpenseId())
                .expenseType(expense.getExpenseType())
                .costCenter(expense.getCostCenter())
                .assetId(expense.getAssetId())
                .hospitalId(expense.getHospitalId())
                .amount(expense.getAmount())
                .currency(expense.getCurrency())
                .expenseDate(expense.getExpenseDate())
                .description(expense.getDescription())
                .referenceId(expense.getReferenceId())
                .build();
    }
}
