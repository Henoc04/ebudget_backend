package com.expertise.ebudget.payementorders.mapper;

import com.expertise.ebudget.payementorders.entity.supplier.Supplier;
import com.expertise.ebudget.payementorders.entity.supplier.SupplierRequest;
import com.expertise.ebudget.payementorders.entity.supplier.SupplierResponse;
import jakarta.validation.Valid;
import org.springframework.stereotype.Service;

@Service
public class SupplierMapper {
    public Supplier toSupplier(@Valid SupplierRequest request) {
        return Supplier.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .taxpayerAccount(request.taxpayerAccount())
                .company(request.company())
                .iban(request.iban())
                .centerId(request.centerId())
                .build();
    }

    public SupplierResponse fromSupplier(Supplier supplier) {

        return new SupplierResponse(
                supplier.getId(),
                supplier.getFirstName(),
                supplier.getLastName(),
                supplier.getTaxpayerAccount(),
                supplier.getCompany(),
                supplier.getIban(),
                supplier.getCenterId()
        );
    }
}
