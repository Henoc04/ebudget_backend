package com.expertise.ebudget.payementorders.controller;

import com.expertise.ebudget.payementorders.entity.supplier.SupplierRequest;
import com.expertise.ebudget.payementorders.entity.supplier.SupplierResponse;
import com.expertise.ebudget.payementorders.service.SupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/v1/suppliers")
@Tag(name = "Suppliers", description = "Supplier management API")
public class SupplierController {

    private final SupplierService service;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.canCreateSupplier()")
    @Operation(summary = "Create a supplier", description = "Creates a new supplier (Admin or Accountant)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Supplier created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions")
    })
    public ResponseEntity<Long> createSupplier(@RequestBody @Valid SupplierRequest request) {
        return ResponseEntity.ok(service.createSupplier(request));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get all suppliers", description = "Retrieves suppliers accessible to the current user")
    @ApiResponse(responseCode = "200", description = "List of suppliers retrieved successfully")
    public ResponseEntity<List<SupplierResponse>> getAllSuppliers() {
        return ResponseEntity.ok(service.getAllSuppliers());
    }

    @GetMapping("/{supplierId}")
    @PreAuthorize("@permissionEvaluator.canAccessSupplier(#supplierId)")
    @Operation(summary = "Get supplier by ID", description = "Retrieves a specific supplier by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Supplier found"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Access denied"),
            @ApiResponse(responseCode = "404", description = "Supplier not found")
    })
    public ResponseEntity<SupplierResponse> getSupplierById(
            @Parameter(description = "Supplier ID") @PathVariable("supplierId") Long supplierId) {
        return ResponseEntity.ok(service.getSupplierById(supplierId));
    }

    @PutMapping
    @PreAuthorize("@permissionEvaluator.canCreateSupplier() and @permissionEvaluator.canAccessSupplier(#request.id())")
    @Operation(summary = "Update a supplier", description = "Updates an existing supplier")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Supplier updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Supplier not found")
    })
    public ResponseEntity<SupplierResponse> updateSupplier(@RequestBody @Valid SupplierRequest request) {
        return ResponseEntity.ok(service.updateSupplier(request));
    }

    @DeleteMapping("/{supplierId}")
    @PreAuthorize("@permissionEvaluator.canCreateSupplier()")
    @Operation(summary = "Delete a supplier", description = "Deletes a supplier by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Supplier deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Supplier not found")
    })
    public ResponseEntity<Void> deleteSupplierById(
            @Parameter(description = "Supplier ID") @PathVariable("supplierId") Long supplierId) {
        service.deleteSupplierById(supplierId);
        return ResponseEntity.noContent().build();
    }
}
