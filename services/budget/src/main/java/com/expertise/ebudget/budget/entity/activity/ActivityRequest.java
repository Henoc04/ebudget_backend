package com.expertise.ebudget.budget.entity.activity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ActivityRequest(
        Long id,
        @NotBlank(message = "The activity name must not be blank")
        String name,
        @NotNull(message = "The budget ID must not be null")
        @Positive(message = "The budget ID must be positive")
        Long budgetId,
        String businessComment
) {
}
