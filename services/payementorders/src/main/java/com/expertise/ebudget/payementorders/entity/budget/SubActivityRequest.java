package com.expertise.ebudget.payementorders.entity.budget;

import java.math.BigDecimal;

public record SubActivityRequest(
        Long id,
        String name,
        Integer quantity,
        Integer frequency,
        BigDecimal unitCost,
        Long activityId,
        Long nomenclatureId,
        Long financingId,
        Integer paidFrequency,
        Integer quantityPaid,
        BigDecimal actualUnitCost
) {
}
