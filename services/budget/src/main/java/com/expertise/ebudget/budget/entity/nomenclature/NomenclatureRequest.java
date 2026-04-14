package com.expertise.ebudget.budget.entity.nomenclature;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record NomenclatureRequest(
        Long id,
        @Positive(message = "The code of nomenclature should be positive")
        Integer code,
        @NotBlank(message = "The name of nomenclature should not be empty")
        String name,
        String description,
        @NotNull(message = "The category ID must not be null")
        @Positive(message = "The category ID must be positive")
        Long categoryId,
        List<Long> proofIds
) {
}
