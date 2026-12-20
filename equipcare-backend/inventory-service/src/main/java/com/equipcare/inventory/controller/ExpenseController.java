package com.equipcare.inventory.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.inventory.dto.ExpenseRequest;
import com.equipcare.inventory.dto.ExpenseResponse;
import com.equipcare.inventory.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Expenses recorded by other services (Phase 4: maintenance costs from maintenance-service). */
@RestController
@RequestMapping("/api/inventory/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @PostMapping
    @PreAuthorize(RoleConstants.IS_MAINTENANCE)
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse recordExpense(@Valid @RequestBody ExpenseRequest request) {
        return expenseService.recordExpense(request);
    }
}
