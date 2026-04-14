package com.expertise.ebudget.payementorders.service;

import com.expertise.ebudget.common.security.annotation.Auditable;
import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import com.expertise.ebudget.payementorders.entity.center.CenterClient;
import com.expertise.ebudget.payementorders.entity.center.CenterResponse;
import com.expertise.ebudget.payementorders.entity.supplier.SupplierRequest;
import com.expertise.ebudget.payementorders.entity.supplier.SupplierResponse;
import com.expertise.ebudget.payementorders.exception.ResourceNotFoundException;
import com.expertise.ebudget.payementorders.mapper.SupplierMapper;
import com.expertise.ebudget.payementorders.repository.SupplierRepository;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@AllArgsConstructor
@Service
public class SupplierService {

    private static final Logger log = LoggerFactory.getLogger(SupplierService.class);

    private final SupplierRepository supplierRepository;
    private final SupplierMapper mapper;
    private final CenterClient centerClient;

    @Transactional
    @Auditable(action = "CREATE", resource = "SUPPLIER", logRequest = true, description = "Create new supplier")
    public Long createSupplier(@Valid SupplierRequest request) {
        log.info("Creating supplier for center ID: {}", request.centerId());
        centerClient.findById(request.centerId())
                .orElseThrow(() -> new ResourceNotFoundException("Center", request.centerId()));
        Long supplierId = supplierRepository.save(mapper.toSupplier(request)).getId();
        log.info("Supplier created with ID: {}", supplierId);
        return supplierId;
    }

    public List<SupplierResponse> getAllSuppliers() {
        log.info("Fetching suppliers");
        SecurityContext context = SecurityContextHolder.getContext();

        if (context == null) {
            return List.of();
        }

        // SUPER_ADMIN sees all suppliers
        if (context.hasRole("SUPER_ADMIN")) {
            log.debug("SuperAdmin user {} - returning all suppliers", context.getUsername());
            return supplierRepository.findAll().stream()
                    .map(mapper::fromSupplier)
                    .toList();
        }

        // ADMIN sees only suppliers from their region's centers
        if (context.hasRole("ADMIN")) {
            Long regionId = context.getRegionId();
            if (regionId == null) {
                log.warn("ADMIN user {} has no regionId", context.getUsername());
                return List.of();
            }
            Set<Long> regionCenterIds = centerClient.getAllCenters().stream()
                    .filter(c -> regionId.equals(c.regionId()))
                    .map(CenterResponse::id)
                    .collect(java.util.stream.Collectors.toSet());
            return supplierRepository.findAll().stream()
                    .filter(s -> s.getCenterId() != null && regionCenterIds.contains(s.getCenterId()))
                    .map(mapper::fromSupplier)
                    .toList();
        }

        // Other users see only suppliers from their accessible centers
        Set<Long> accessibleCenterIds = context.getAccessibleCenterIds();
        if (accessibleCenterIds == null || accessibleCenterIds.isEmpty()) {
            log.warn("User {} has no accessible centers", context.getUsername());
            return List.of();
        }

        return supplierRepository.findAll().stream()
                .filter(s -> s.getCenterId() != null && accessibleCenterIds.contains(s.getCenterId()))
                .map(mapper::fromSupplier)
                .toList();
    }

    public SupplierResponse getSupplierById(Long supplierId) {
        log.debug("Fetching supplier with ID: {}", supplierId);
        var supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", supplierId));
        return mapper.fromSupplier(supplier);
    }

    @Transactional
    @Auditable(action = "UPDATE", resource = "SUPPLIER", logRequest = true, description = "Update supplier")
    public SupplierResponse updateSupplier(@Valid SupplierRequest request) {
        log.info("Updating supplier with ID: {}", request.id());
        var supplier = supplierRepository.findById(request.id())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", request.id()));
        supplier.setFirstName(request.firstName());
        supplier.setLastName(request.lastName());
        supplier.setTaxpayerAccount(request.taxpayerAccount());
        supplier.setCompany(request.company());
        supplier.setIban(request.iban());

        supplierRepository.save(supplier);
        log.info("Supplier updated successfully: {}", request.id());
        return mapper.fromSupplier(supplier);
    }

    @Transactional
    @Auditable(action = "DELETE", resource = "SUPPLIER", description = "Delete supplier")
    public void deleteSupplierById(Long supplierId) {
        log.info("Deleting supplier with ID: {}", supplierId);
        var supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", supplierId));
        supplierRepository.delete(supplier);
        log.info("Supplier deleted successfully: {}", supplierId);
    }
}
