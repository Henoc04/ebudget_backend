package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.budget.BudgetAuditLog;
import com.expertise.ebudget.budget.entity.budget.BudgetStatus;
import com.expertise.ebudget.budget.repository.BudgetAuditLogRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@AllArgsConstructor
public class BudgetAuditService {

    private final BudgetAuditLogRepository repository;

    @Transactional(propagation = Propagation.REQUIRED)
    public void log(Long budgetId, BudgetStatus from, BudgetStatus to, String performedBy, String comment) {
        repository.save(BudgetAuditLog.builder()
                .budgetId(budgetId)
                .fromStatus(from)
                .toStatus(to)
                .performedBy(performedBy != null ? performedBy : "system")
                .comment(comment)
                .performedAt(LocalDateTime.now())
                .build());
    }

    public List<BudgetAuditLog> getAuditTrail(Long budgetId) {
        return repository.findByBudgetIdOrderByPerformedAtAsc(budgetId);
    }
}