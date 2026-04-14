package com.expertise.ebudget.budget.entity.proof;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record NomenclatureProofRequest(
        Long id,
        @NotBlank(message = "The name of nomenclature proof should not be empty")
        String name,
        List<Long> nomenclatureIds
) {
}
