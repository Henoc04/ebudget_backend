package com.expertise.ebudget.payementorders.controller;

import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransferRequest;
import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransferResponse;
import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransferStatus;
import com.expertise.ebudget.payementorders.service.WireTransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api/v1/wiretransfers")
@Tag(name = "WireTransfers", description = "Wire transfer management API")
@PreAuthorize("@permissionEvaluator.hasPermission('PAYMENT_READ')")
public class WireTransferController {

    private static final Logger log = LoggerFactory.getLogger(WireTransferController.class);

    private final WireTransferService service;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('PAYMENT_CREATE')")
    @Operation(summary = "Create a wire transfer", description = "Creates a new wire transfer")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Wire transfer created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data or balance exceeded"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Budget not found")
    })
    public ResponseEntity<Long> createWireTransfer(@RequestBody @Valid WireTransferRequest request) {
        Long id = service.createWireTransfer(request);
        log.info("Wire transfer created with ID: {}", id);
        return ResponseEntity.status(HttpStatus.CREATED).body(id);
    }

    @GetMapping
    @Operation(summary = "Get all wire transfers", description = "Retrieves list of wire transfers (filtered by accessible centers)")
    @ApiResponse(responseCode = "200", description = "List of wire transfers retrieved successfully")
    public ResponseEntity<List<WireTransferResponse>> getAllWireTransfers() {
        return ResponseEntity.ok(service.getAllWireTransfers());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get wire transfer by ID", description = "Retrieves a specific wire transfer by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Wire transfer retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Wire transfer not found")
    })
    public ResponseEntity<WireTransferResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getWireTransferById(id));
    }

    @GetMapping("/budget/{budgetId}")
    @Operation(summary = "Get wire transfers by budget", description = "Retrieves all wire transfers for a given budget ID")
    @ApiResponse(responseCode = "200", description = "List of wire transfers for the budget")
    public ResponseEntity<List<WireTransferResponse>> getByBudget(@PathVariable Long budgetId) {
        return ResponseEntity.ok(service.getWireTransfersByBudget(budgetId));
    }

    @PutMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('PAYMENT_UPDATE')")
    @Operation(summary = "Update a wire transfer", description = "Updates an existing DRAFT wire transfer")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Wire transfer updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request or transfer is not in DRAFT status"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Wire transfer not found")
    })
    public ResponseEntity<WireTransferResponse> updateWireTransfer(@RequestBody @Valid WireTransferRequest request) {
        return ResponseEntity.ok(service.updateWireTransfer(request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("@permissionEvaluator.hasPermission('PAYMENT_APPROVE')")
    @Operation(summary = "Change wire transfer status", description = "Changes the status of a wire transfer following allowed transitions")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status changed successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid status transition"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Wire transfer not found")
    })
    public ResponseEntity<WireTransferResponse> changeStatus(
            @PathVariable Long id,
            @RequestParam WireTransferStatus status,
            @RequestParam(required = false) String comment) {
        return ResponseEntity.ok(service.changeStatus(id, status, comment));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permissionEvaluator.hasPermission('PAYMENT_DELETE')")
    @Operation(summary = "Delete a wire transfer", description = "Deletes a DRAFT wire transfer")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Wire transfer deleted successfully"),
            @ApiResponse(responseCode = "400", description = "Transfer is not in DRAFT status"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Wire transfer not found")
    })
    public ResponseEntity<Void> deleteWireTransfer(@PathVariable Long id) {
        service.deleteWireTransfer(id);
        return ResponseEntity.noContent().build();
    }
}
