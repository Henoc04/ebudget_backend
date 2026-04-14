package com.expertise.ebudget.payementorders.entity.wiretransfer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record WireTransferRequest(
        Long id,

        @NotNull(message = "The budget ID must not be null")
        Long budgetId,

        String reference,

        @NotNull(message = "The amount must not be null")
        @Positive(message = "The amount must be a positive number")
        BigDecimal amount,

        @NotBlank(message = "The recipient name must not be blank")
        String recipientName,

        @NotBlank(message = "The recipient account must not be blank")
        String recipientAccount,

        @NotBlank(message = "The recipient bank must not be blank")
        String recipientBank,

        String description,

        LocalDate date,

        WireTransferStatus status
) {
}
