package com.expertise.ebudget.payementorders.entity.budget;

import java.util.List;

public record ActivityResponse(
        Long id,
        String name,
        Long budgetId,
        List<SubActivityResponse> subActivities
) {
}
