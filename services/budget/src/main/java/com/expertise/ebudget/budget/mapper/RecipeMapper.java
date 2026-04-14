package com.expertise.ebudget.budget.mapper;

import com.expertise.ebudget.budget.entity.budgetFunding.BudgetFunding;
import com.expertise.ebudget.budget.entity.recipe.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class RecipeMapper {

    public Recipe toRecipe(BudgetFunding budgetFunding, @Valid RecipeRequest request) {
        boolean isFbp = budgetFunding.getFinancing() != null
                && budgetFunding.getFinancing().getName().toUpperCase().contains("FBP");
        RecipeStatus initialStatus = isFbp ? RecipeStatus.EN_ATTENTE_PAIEMENT : RecipeStatus.PREVISIONNEL;
        return Recipe.builder()
                .name(request.name())
                .plafond(request.plafond())
                .scorePercentage(request.scorePercentage())
                .amount(calculateAmount(request))
                .status(initialStatus)
                .budgetFunding(budgetFunding)
                .build();
    }

    public RecipeResponse fromRecipe(Recipe recipe) {
        return new RecipeResponse(
                recipe.getId(),
                recipe.getName(),
                recipe.getPlafond(),
                recipe.getScorePercentage(),
                recipe.getAmount(),
                recipe.getStatus(),
                recipe.getBudgetFunding().getId(),
                recipe.getNote(),
                recipe.getSubmittedAtStas(),
                recipe.getValidatedAtStas(),
                recipe.getValidatedByStas(),
                recipe.getSubmittedAtChef(),
                recipe.getValidatedAtChef(),
                recipe.getValidatedByChef(),
                recipe.getNotifiedAt(),
                recipe.getPaymentDate()
        );
    }

    /** Montant = plafond × score/100, ou montant direct si plafond/score absents */
    private BigDecimal calculateAmount(RecipeRequest request) {
        if (request.plafond() != null && request.scorePercentage() != null) {
            return request.plafond()
                    .multiply(request.scorePercentage())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
        return request.amount() != null ? request.amount() : BigDecimal.ZERO;
    }
}
