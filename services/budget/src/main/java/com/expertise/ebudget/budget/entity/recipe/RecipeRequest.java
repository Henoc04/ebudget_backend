package com.expertise.ebudget.budget.entity.recipe;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record RecipeRequest(
        Long id,
        @NotBlank(message = "Le nom de la recette ne doit pas être vide")
        String name,
        /** Plafond FBP — si fourni avec scorePercentage, le montant est calculé automatiquement */
        @Positive(message = "Le plafond doit être un nombre positif")
        BigDecimal plafond,
        /** Score de performance obtenu (0–100) */
        @DecimalMin(value = "0.0", message = "Le score doit être >= 0")
        @DecimalMax(value = "100.0", message = "Le score doit être <= 100")
        BigDecimal scorePercentage,
        /** Montant direct (utilisé si plafond/score ne sont pas fournis) */
        @Positive(message = "Le montant doit être un nombre positif")
        BigDecimal amount,
        RecipeStatus status,
        @NotNull(message = "Le financement ne doit pas être nul")
        Long budgetFundingId
) {
}
