package com.expertise.ebudget.payementorders.entity.supplier;

public record SupplierResponse(
        Long id,
        String firstName,
        String lastName,
        String taxpayerAccount,
        String company,
        String iban,
        Long centerId
) {
}
