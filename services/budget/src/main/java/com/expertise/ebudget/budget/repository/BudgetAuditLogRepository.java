package com.expertise.ebudget.budget.repository;

import com.expertise.ebudget.budget.entity.budget.BudgetAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BudgetAuditLogRepository extends JpaRepository<BudgetAuditLog, Long> {
    List<BudgetAuditLog> findByBudgetIdOrderByPerformedAtAsc(Long budgetId);
}