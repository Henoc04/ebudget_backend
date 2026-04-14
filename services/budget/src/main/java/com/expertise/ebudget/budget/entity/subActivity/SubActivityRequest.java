package com.expertise.ebudget.budget.entity.subActivity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SubActivityRequest(
        Long id,
        @NotBlank(message = "The sub-activity name must not be blank")
        String name,
        @NotNull(message = "The quantity must not be null")
        @Positive(message = "The quantity must be positive")
        Integer quantity,
        @NotNull(message = "The frequency must not be null")
        @Positive(message = "The frequency must be positive")
        Integer frequency,
        @NotNull(message = "The unit cost must not be null")
        @PositiveOrZero(message = "The unit cost must be positive or zero")
        BigDecimal unitCost,
        @NotNull(message = "The activity ID must not be null")
        @Positive(message = "The activity ID must be positive")
        Long activityId,
        @NotNull(message = "The nomenclature ID must not be null")
        @Positive(message = "The nomenclature ID must be positive")
        Long nomenclatureId,
        @NotNull(message = "The financing ID must not be null")
        @Positive(message = "The financing ID must be positive")
        Long financingId,
        @PositiveOrZero(message = "The paid frequency must be positive or zero")
        Integer paidFrequency,
        @PositiveOrZero(message = "The quantity paid must be positive or zero")
        Integer quantityPaid,
        @PositiveOrZero(message = "The actual unit cost must be positive or zero")
        BigDecimal actualUnitCost,
        String businessComment
) {
}
