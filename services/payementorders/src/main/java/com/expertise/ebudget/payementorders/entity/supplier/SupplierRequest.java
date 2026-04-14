package com.expertise.ebudget.payementorders.entity.supplier;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SupplierRequest(
        Long id,
        @NotNull(message = "The first name must not be null")
        String firstName,
        @NotNull(message = "The last name must not be null")
        String lastName,
        @NotNull(message = "The taxpayer account must not be null")
        String taxpayerAccount,
        @NotNull(message = "The company name must not be null")
        String company,
        @NotNull(message = "The supplier IBAN must not be null")
        String iban,
        @Positive(message = "The center ID must be a positive number")
        Long centerId
) {
}
