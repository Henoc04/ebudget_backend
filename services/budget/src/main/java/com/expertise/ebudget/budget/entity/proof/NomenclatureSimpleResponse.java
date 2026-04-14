package com.expertise.ebudget.budget.entity.proof;

/**
 * Simplified nomenclature response for use within NomenclatureProofResponse.
 * Avoids circular references by only including essential fields.
 */
public record NomenclatureSimpleResponse(
        Long id,
        Integer code,
        String name
) {
}
