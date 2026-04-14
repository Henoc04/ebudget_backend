package com.expertise.ebudget.budget.controller;

import com.expertise.ebudget.budget.entity.financing.FinancingRequest;
import com.expertise.ebudget.budget.entity.financing.FinancingResponse;
import com.expertise.ebudget.budget.service.FinancingService;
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
@RequestMapping("/api/v1/financing")
@Tag(name = "Financing", description = "Financing management API")
@PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ')")
public class FinancingController {

    private final FinancingService service;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_CREATE')")
    @Operation(summary = "Create a financing", description = "Creates a new financing source")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Financing created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public ResponseEntity<Long> createFinancing(@RequestBody @Valid FinancingRequest request) {
        return ResponseEntity.ok(service.createFinancing(request));
    }

    @GetMapping
    @Operation(summary = "Get all financing", description = "Retrieves a list of all financing sources")
    @ApiResponse(responseCode = "200", description = "List of financing sources retrieved successfully")
    public ResponseEntity<List<FinancingResponse>> getAllFinancing() {
        return ResponseEntity.ok(service.getAllFinancing());
    }

    @GetMapping("/{financingId}")
    @Operation(summary = "Get financing by ID", description = "Retrieves a specific financing source by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Financing found"),
            @ApiResponse(responseCode = "404", description = "Financing not found")
    })
    public ResponseEntity<FinancingResponse> getFinancingById(
            @Parameter(description = "Financing ID") @PathVariable("financingId") Long financingId) {
        return ResponseEntity.ok(service.getFinancingById(financingId));
    }

    @PutMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE')")
    @Operation(summary = "Update a financing", description = "Updates an existing financing source")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Financing updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "404", description = "Financing not found")
    })
    public ResponseEntity<FinancingResponse> updateFinancing(@RequestBody @Valid FinancingRequest request) {
        return ResponseEntity.ok(service.updateFinancing(request));
    }

    @DeleteMapping("/{financingId}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_DELETE')")
    @Operation(summary = "Delete a financing", description = "Deletes a financing source by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Financing deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Financing not found")
    })
    public ResponseEntity<Void> deleteFinancingById(
            @Parameter(description = "Financing ID") @PathVariable("financingId") Long financingId) {
        service.deleteFinancingById(financingId);
        return ResponseEntity.noContent().build();
    }
}
