package com.expertise.ebudget.payementorders.repository;

import com.expertise.ebudget.payementorders.entity.supplier.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
}
