package com.expertise.ebudget.payementorders.entity.budget;

import java.util.List;

public record BudgetResponse(
        Long id,
        Integer year,
        String description,
        Long centerId,
        List<ActivityResponse> activities
) {
}
