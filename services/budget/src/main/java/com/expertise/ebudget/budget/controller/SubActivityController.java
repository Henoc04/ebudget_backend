package com.expertise.ebudget.budget.controller;

import com.expertise.ebudget.budget.entity.financing.FinancingBalanceByBudget;
import com.expertise.ebudget.budget.entity.nomenclature.NomenclatureBalanceByBudget;
import com.expertise.ebudget.budget.entity.subActivity.SubActivityRequest;
import com.expertise.ebudget.budget.entity.subActivity.SubActivityResponse;
import com.expertise.ebudget.budget.service.SubActivityService;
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
@RequestMapping("/api/v1/subactivities")
@Tag(name = "Sub-Activities", description = "Sub-activity management API")
@PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ')")
public class SubActivityController {

    private final SubActivityService service;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_CREATE')")
    @Operation(summary = "Create a sub-activity", description = "Creates a new sub-activity for an activity")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sub-activity created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public ResponseEntity<Long> createSubActivity(@RequestBody @Valid SubActivityRequest request) {
        return ResponseEntity.ok(service.createSubActivity(request));
    }

    @GetMapping
    @Operation(summary = "Get all sub-activities", description = "Retrieves a list of all sub-activities")
    @ApiResponse(responseCode = "200", description = "List of sub-activities retrieved successfully")
    public ResponseEntity<List<SubActivityResponse>> getAllSubActivities() {
        return ResponseEntity.ok(service.getAllSubActivities());
    }

    @PutMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE')")
    @Operation(summary = "Update a sub-activity", description = "Updates an existing sub-activity")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sub-activity updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "404", description = "Sub-activity not found")
    })
    public ResponseEntity<SubActivityResponse> updateSubActivity(@RequestBody @Valid SubActivityRequest request) {
        return ResponseEntity.ok(service.updateSubActivity(request));
    }

    @GetMapping("/{subActivityId}")
    @Operation(summary = "Get sub-activity by ID", description = "Retrieves a specific sub-activity by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sub-activity found"),
            @ApiResponse(responseCode = "404", description = "Sub-activity not found")
    })
    public ResponseEntity<SubActivityResponse> getSubActivityById(
            @Parameter(description = "Sub-activity ID") @PathVariable("subActivityId") Long subActivityId) {
        return ResponseEntity.ok(service.getSubActivityById(subActivityId));
    }

    @DeleteMapping("/{subActivityId}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_DELETE')")
    @Operation(summary = "Delete a sub-activity", description = "Deletes a sub-activity by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Sub-activity deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Sub-activity not found")
    })
    public ResponseEntity<Void> deleteSubActivityById(
            @Parameter(description = "Sub-activity ID") @PathVariable("subActivityId") Long subActivityId) {
        service.deleteSubActivityById(subActivityId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{budgetId}/balance")
    @Operation(summary = "Get balance by financing", description = "Retrieves financing balance for a specific budget")
    @ApiResponse(responseCode = "200", description = "Balance retrieved successfully")
    public ResponseEntity<List<FinancingBalanceByBudget>> getBalanceByFinancing(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId) {
        return ResponseEntity.ok(service.getBalanceByFinancing(budgetId));
    }

    @GetMapping("/{budgetId}/nomenclature/balance")
    @Operation(summary = "Get nomenclature balance by budget", description = "Retrieves nomenclature balance for a specific budget")
    @ApiResponse(responseCode = "200", description = "Nomenclature balance retrieved successfully")
    public ResponseEntity<List<NomenclatureBalanceByBudget>> getNomenclatureBalanceByBudget(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId) {
        return ResponseEntity.ok(service.getNomenclatureBalanceByBudget(budgetId));
    }
}
