package com.expertise.ebudget.budget.entity.budget;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record BudgetRequest(
        Long id,
        @NotNull(message = "The year must not be null")
        @Positive(message = "The year must be a positive number")
        Integer year,
        String description,
        @NotNull(message = "The center ID must not be null")
        @Positive(message = "The center ID must be positive")
        Long centerId,
        String businessComment,
        List<Long> proofIds
) {
}
