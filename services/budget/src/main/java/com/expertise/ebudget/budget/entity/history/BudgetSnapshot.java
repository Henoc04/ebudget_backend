package com.expertise.ebudget.budget.entity.history;

import com.expertise.ebudget.budget.entity.budget.BudgetStatus;

import java.math.BigDecimal;
import java.util.List;

public record BudgetSnapshot(
        Long id,
        Integer year,
        String description,
        Long centerId,
        BudgetStatus status,
        Integer version,
        List<ActivitySnapshot> activities
) {
    public record ActivitySnapshot(
            Long id,
            String name,
            List<SubActivitySnapshot> subActivities
    ) {}

    public record SubActivitySnapshot(
            Long id,
            String name,
            Integer quantity,
            Integer frequency,
            BigDecimal unitCost,
            Long nomenclatureId,
            String nomenclatureName,
            Long financingId,
            String financingName,
            Integer paidFrequency,
            Integer quantityPaid,
            BigDecimal actualUnitCost
    ) {}
}
