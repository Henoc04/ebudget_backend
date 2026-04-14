package com.expertise.ebudget.budget.entity.proof;

import java.util.List;

public record NomenclatureProofResponse(
        Long id,
        String name,
        List<NomenclatureSimpleResponse> nomenclatures
) {
}
