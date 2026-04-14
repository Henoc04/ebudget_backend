package com.expertise.ebudget.payementorders.entity.budget;

import java.math.BigDecimal;

public record SubActivityResponse(
        Long id,
        String name,
        Integer quantity,
        Integer frequency,
        BigDecimal unitCost,
        Long activityId,
        NomenclatureResponse nomenclature,
        FinancingResponse financing,
        Integer paidFrequency,
        Integer quantityPaid,
        BigDecimal actualUnitCost
) {
}
