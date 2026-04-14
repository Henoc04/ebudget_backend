package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.budget.Budget;
import com.expertise.ebudget.budget.entity.center.CenterClient;
import com.expertise.ebudget.budget.entity.dashboard.DashboardStatsResponse;
import com.expertise.ebudget.budget.entity.recipe.Recipe;
import com.expertise.ebudget.budget.entity.recipe.RecipeStatus;
import com.expertise.ebudget.budget.repository.BudgetRepository;
import com.expertise.ebudget.budget.repository.RecipeRepository;
import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardService.class);

    private final BudgetRepository budgetRepository;
    private final RecipeRepository recipeRepository;
    private final CenterClient centerClient;

    @Transactional(readOnly = true)
    public DashboardStatsResponse getStats() {
        SecurityContext context = SecurityContextHolder.getContext();

        List<Budget> budgets = getAccessibleBudgets(context);
        List<Recipe> recipes = recipeRepository.findAll();

        // Filter recipes to those belonging to accessible budgets
        Set<Long> accessibleBudgetIds = budgets.stream()
                .map(Budget::getId)
                .collect(Collectors.toSet());
        List<Recipe> accessibleRecipes = recipes.stream()
                .filter(r -> r.getBudgetFunding() != null
                        && r.getBudgetFunding().getBudget() != null
                        && accessibleBudgetIds.contains(r.getBudgetFunding().getBudget().getId()))
                .toList();

        // Budget aggregations
        long totalBudgets = budgets.size();
        Map<String, Long> budgetsByStatus = budgets.stream()
                .collect(Collectors.groupingBy(b -> b.getStatus().name(), Collectors.counting()));

        // Recipe aggregations
        long totalRecipes = accessibleRecipes.size();
        BigDecimal totalRecipeAmount = accessibleRecipes.stream()
                .map(r -> r.getAmount() != null ? r.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPaidRecipeAmount = accessibleRecipes.stream()
                .filter(r -> r.getStatus() == RecipeStatus.PAIEMENT_CONSTATE)
                .map(r -> r.getAmount() != null ? r.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Long> recipesByStatus = accessibleRecipes.stream()
                .collect(Collectors.groupingBy(r -> r.getStatus().name(), Collectors.counting()));
        long pendingValidationCount = accessibleRecipes.stream()
                .filter(r -> r.getStatus() == RecipeStatus.EN_ATTENTE_STAS
                        || r.getStatus() == RecipeStatus.EN_ATTENTE_CHEF
                        || r.getStatus() == RecipeStatus.EN_ATTENTE_PAIEMENT)
                .count();

        // Center balance from Feign client
        Long centerId = context != null ? context.getTenantId() : null;
        BigDecimal centerBalance = null;
        if (centerId != null) {
            centerBalance = centerClient.findById(centerId)
                    .map(c -> c.amount())
                    .orElse(null);
        }

        log.debug("Dashboard stats computed: {} budgets, {} recipes, {} pending",
                totalBudgets, totalRecipes, pendingValidationCount);

        return new DashboardStatsResponse(
                totalBudgets,
                BigDecimal.ZERO, // budget amount not stored at budget level
                budgetsByStatus,
                totalRecipes,
                totalRecipeAmount,
                totalPaidRecipeAmount,
                recipesByStatus,
                pendingValidationCount,
                centerId,
                centerBalance
        );
    }

    private List<Budget> getAccessibleBudgets(SecurityContext context) {
        List<Budget> all = budgetRepository.findAll();
        if (context == null) {
            return List.of();
        }
        if (context.hasRole("SUPER_ADMIN") || context.hasRole("ADMIN")) {
            return all;
        }
        Set<Long> centerIds = context.getAccessibleCenterIds();
        if (centerIds == null || centerIds.isEmpty()) {
            return List.of();
        }
        return all.stream()
                .filter(b -> centerIds.contains(b.getCenterId()))
                .toList();
    }
}
