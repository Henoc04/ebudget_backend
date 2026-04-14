package com.expertise.ebudget.budget.entity.budget;

import jakarta.validation.constraints.NotNull;

public record BudgetStatusChangeRequest(
        @NotNull(message = "New status is required")
        BudgetStatus newStatus,
        String businessComment
) {
}
