package com.expertise.ebudget.budget.entity.nomenclature;

import com.expertise.ebudget.budget.entity.proof.NomenclatureProofResponse;

import java.util.List;

public record NomenclatureResponse(
        Long id,
        Integer code,
        String name,
        String description,
        CategoryResponse category,
        List<NomenclatureProofResponse> nomenclatureProofs
) {
}
