package com.expertise.ebudget.budget.entity.history;

import java.time.LocalDateTime;

public record BudgetHistoryResponse(
        Long id,
        Long budgetId,
        Integer budgetYear,
        Long centerId,
        BudgetSnapshot snapshot,
        LocalDateTime modifiedAt,
        String modifiedBy,
        String modifiedByUserId,
        BudgetActionType actionType,
        String businessComment,
        Integer version
) {
}
