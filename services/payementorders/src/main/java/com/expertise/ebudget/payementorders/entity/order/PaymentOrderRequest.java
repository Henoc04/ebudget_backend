package com.expertise.ebudget.payementorders.entity.order;


import com.expertise.ebudget.payementorders.entity.budget.SubActivityResponse;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

public record PaymentOrderRequest(
        Long id,
        @NotBlank(message = "The order number must not be blank")
        String orderNumber,
        @NotBlank(message = "The payment method must not be blank")
        String paymentMethod,
        @NotNull(message = "The amount must not be null")
        @Positive(message = "The amount must be a positive number")
        BigDecimal amount,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
        @DateTimeFormat(pattern = "dd-MM-yyyy")
        @NotNull(message = "The date must not be null")
        Date date,
        @NotNull(message = "The budget ID must not be null")
        @Positive(message = "The budget ID must be a positive number")
        Long budgetId,
        String typeDepense,
        @Positive(message = "The line code must be a positive number")
        Integer lineCode,
        @NotBlank(message = "The status must not be blank")
        String status,
        String description,
        @NotEmpty(message = "The order must include one or more sub-activities")
        List<SubActivityResponse> listSubActivities,
        @NotNull(message = "The supplier ID must not be null")
        @Positive(message = "The supplier ID must be a positive number")
        Long supplierId
) {
}
