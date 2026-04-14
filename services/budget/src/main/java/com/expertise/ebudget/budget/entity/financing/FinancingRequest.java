package com.expertise.ebudget.budget.entity.financing;

import jakarta.validation.constraints.NotBlank;

public record FinancingRequest(
        Long id,
        @NotBlank(message = "The name should not be empty")
        String name,
        String description
) {
}
