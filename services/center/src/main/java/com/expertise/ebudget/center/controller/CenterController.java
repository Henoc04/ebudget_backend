package com.expertise.ebudget.center.controller;

import com.expertise.ebudget.center.entity.CenterRequest;
import com.expertise.ebudget.center.entity.CenterResponse;
import com.expertise.ebudget.center.entity.StructureType;
import com.expertise.ebudget.center.service.CenterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/v1/centers")
@Tag(name = "Center", description = "Cost center management API")
public class CenterController {

    private final CenterService service;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.canCreateCenter()")
    @Operation(summary = "Create a new center")
    @ApiResponse(responseCode = "200", description = "Center created successfully")
    @ApiResponse(responseCode = "400", description = "Invalid request data")
    @ApiResponse(responseCode = "403", description = "Forbidden - Admin role required")
    public ResponseEntity<Long> createCenter(@RequestBody @Valid CenterRequest request) {
        return ResponseEntity.ok(service.createCenter(request));
    }

    @GetMapping
    @PreAuthorize("@permissionEvaluator.canReadCenters()")
    @Operation(summary = "Get centers", description = "Retrieves centers; optionally filter by regionId and/or type")
    @ApiResponse(responseCode = "200", description = "List of centers")
    public ResponseEntity<List<CenterResponse>> getCenters(
            @RequestParam(required = false) Long regionId,
            @RequestParam(required = false) StructureType type) {
        if (regionId != null && type != null) {
            return ResponseEntity.ok(service.getCentersByRegionAndType(regionId, type));
        } else if (regionId != null) {
            return ResponseEntity.ok(service.getCentersByRegion(regionId));
        } else if (type != null) {
            return ResponseEntity.ok(service.getCentersByType(type));
        }
        return ResponseEntity.ok(service.getAllCenters());
    }

    @GetMapping("/{id}")
    @PreAuthorize("@permissionEvaluator.canReadCenters() and @permissionEvaluator.canAccessCenter(#id)")
    @Operation(summary = "Get center by ID")
    @ApiResponse(responseCode = "200", description = "Center found")
    @ApiResponse(responseCode = "403", description = "Access denied")
    @ApiResponse(responseCode = "404", description = "Center not found")
    public ResponseEntity<CenterResponse> getCenter(
            @Parameter(description = "Center ID") @PathVariable("id") Long id) {
        return ResponseEntity.ok(service.getCenter(id));
    }

    @PutMapping
    @PreAuthorize("@permissionEvaluator.canUpdateCenter(#request.id())")
    @Operation(summary = "Update a center")
    @ApiResponse(responseCode = "200", description = "Center updated successfully")
    @ApiResponse(responseCode = "400", description = "Invalid request data")
    @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions")
    @ApiResponse(responseCode = "404", description = "Center not found")
    public ResponseEntity<CenterResponse> updateCenter(@RequestBody @Valid CenterRequest request) {
        return ResponseEntity.ok(service.update(request));
    }

    @PatchMapping("/{id}/balance")
    @PreAuthorize("@permissionEvaluator.canUpdateCenter(#id)")
    @Operation(summary = "Update center bank balance", description = "Internal endpoint used by budget/payment-order services after recipe or order validation")
    @ApiResponse(responseCode = "204", description = "Balance updated")
    @ApiResponse(responseCode = "403", description = "Forbidden")
    @ApiResponse(responseCode = "404", description = "Center not found")
    public ResponseEntity<Void> updateBalance(
            @PathVariable Long id,
            @RequestBody java.math.BigDecimal newBalance) {
        service.updateBalance(id, newBalance);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/manager")
    @PreAuthorize("@permissionEvaluator.canCreateCenter()")
    @Operation(summary = "Assign a manager to a center")
    @ApiResponse(responseCode = "200", description = "Manager assigned")
    @ApiResponse(responseCode = "404", description = "Center not found")
    public ResponseEntity<CenterResponse> assignManager(
            @PathVariable Long id,
            @RequestParam Long managerId) {
        return ResponseEntity.ok(service.assignManager(id, managerId));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permissionEvaluator.canDeleteCenter(#id)")
    @Operation(summary = "Delete a center")
    @ApiResponse(responseCode = "204", description = "Center deleted successfully")
    @ApiResponse(responseCode = "403", description = "Forbidden - Admin role required")
    @ApiResponse(responseCode = "404", description = "Center not found")
    public ResponseEntity<Void> deleteCenterById(
            @Parameter(description = "Center ID") @PathVariable("id") Long id) {
        service.deleteCenterById(id);
        return ResponseEntity.noContent().build();
    }
}