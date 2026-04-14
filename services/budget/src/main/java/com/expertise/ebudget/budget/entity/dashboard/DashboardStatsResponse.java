package com.expertise.ebudget.budget.entity.dashboard;

import java.math.BigDecimal;
import java.util.Map;

public record DashboardStatsResponse(
        // Budget stats
        long totalBudgets,
        BigDecimal totalBudgetAmount,
        Map<String, Long> budgetsByStatus,

        // Recipe / FBP stats
        long totalRecipes,
        BigDecimal totalRecipeAmount,
        BigDecimal totalPaidRecipeAmount,
        Map<String, Long> recipesByStatus,
        long pendingValidationCount,

        // Center balance (from context)
        Long centerId,
        BigDecimal centerBalance
) {}
