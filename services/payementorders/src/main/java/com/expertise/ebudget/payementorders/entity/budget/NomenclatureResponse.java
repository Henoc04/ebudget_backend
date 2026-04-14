package com.expertise.ebudget.payementorders.entity.budget;

public record NomenclatureResponse(
        Long id,
        Integer code,
        String name,
        String description,
        CategoryResponse category
) {
}
