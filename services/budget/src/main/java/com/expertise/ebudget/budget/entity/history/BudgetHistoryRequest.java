package com.expertise.ebudget.budget.entity.history;

import jakarta.validation.constraints.NotNull;

public record BudgetHistoryRequest(
        @NotNull(message = "Budget ID is required")
        Long budgetId,
        @NotNull(message = "Action type is required")
        BudgetActionType actionType,
        String businessComment
) {
}
