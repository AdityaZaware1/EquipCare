package com.equipcare.inventory.repository;

import com.equipcare.inventory.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Database access for inventory.expense.
 */
public interface ExpenseRepository extends JpaRepository<Expense, String> {

    List<Expense> findByAssetId(String assetId);

    @Query(value = "SELECT nextval('inventory.expense_id_seq')", nativeQuery = true)
    long getNextExpenseNumber();
}
