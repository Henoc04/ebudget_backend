package com.expertise.ebudget.budget.entity.recipe;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RecipeResponse(
        Long id,
        String name,
        BigDecimal plafond,
        BigDecimal scorePercentage,
        BigDecimal amount,
        RecipeStatus status,
        Long budgetFundingId,
        String note,
        LocalDateTime submittedAtStas,
        LocalDateTime validatedAtStas,
        String validatedByStas,
        LocalDateTime submittedAtChef,
        LocalDateTime validatedAtChef,
        String validatedByChef,
        LocalDateTime notifiedAt,
        LocalDateTime paymentDate
) {
}
