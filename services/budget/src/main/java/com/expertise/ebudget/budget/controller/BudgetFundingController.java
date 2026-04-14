package com.expertise.ebudget.budget.controller;

import com.expertise.ebudget.budget.entity.budgetFunding.BudgetFundingRequest;
import com.expertise.ebudget.budget.entity.budgetFunding.BudgetFundingResponse;
import com.expertise.ebudget.budget.service.BudgetFundingService;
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
@RequestMapping("/api/v1/budgetfundings")
@Tag(name = "Budget Fundings", description = "Budget funding management API")
@PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ')")
public class BudgetFundingController {

    private final BudgetFundingService service;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_CREATE')")
    @Operation(summary = "Create a budget funding", description = "Creates a new budget funding allocation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Budget funding created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public ResponseEntity<Long> createBudgetFunding(@RequestBody @Valid BudgetFundingRequest request) {
        return ResponseEntity.ok(service.createBudgetFunding(request));
    }

    @GetMapping
    @Operation(summary = "Get all budget fundings", description = "Retrieves a list of all budget fundings")
    @ApiResponse(responseCode = "200", description = "List of budget fundings retrieved successfully")
    public ResponseEntity<List<BudgetFundingResponse>> getAllBudgetFundings() {
        return ResponseEntity.ok(service.getAllBudgetFundings());
    }

    @GetMapping("/{budgetFundingId}")
    @Operation(summary = "Get budget funding by ID", description = "Retrieves a specific budget funding by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Budget funding found"),
            @ApiResponse(responseCode = "404", description = "Budget funding not found")
    })
    public ResponseEntity<BudgetFundingResponse> getBudgetFundingById(
            @Parameter(description = "Budget Funding ID") @PathVariable("budgetFundingId") Long budgetFundingId) {
        return ResponseEntity.ok(service.getBudgetFundingById(budgetFundingId));
    }

    @GetMapping("/budget/{budgetId}")
    @Operation(summary = "Get budget fundings by budget", description = "Retrieves all fundings for a specific budget")
    @ApiResponse(responseCode = "200", description = "List of budget fundings retrieved successfully")
    public ResponseEntity<List<BudgetFundingResponse>> getBudgetFundingsByBudgetId(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId) {
        return ResponseEntity.ok(service.getBudgetFundingsByBudgetId(budgetId));
    }

    @GetMapping("/budgetfinancing/{budgetId}/{financingId}")
    @Operation(summary = "Get budget funding by budget and financing", description = "Retrieves a specific funding for a budget and financing combination")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Budget funding found"),
            @ApiResponse(responseCode = "404", description = "Budget funding not found")
    })
    public ResponseEntity<BudgetFundingResponse> getBudgetFundingsByBudgetIdAndFinancingId(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId,
            @Parameter(description = "Financing ID") @PathVariable("financingId") Long financingId) {
        return ResponseEntity.ok(service.getBudgetFundingsByBudgetIdAndFinancingId(budgetId, financingId));
    }

    @PutMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE')")
    @Operation(summary = "Update a budget funding", description = "Updates an existing budget funding")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Budget funding updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "404", description = "Budget funding not found")
    })
    public ResponseEntity<BudgetFundingResponse> updateBudgetFunding(@RequestBody @Valid BudgetFundingRequest request) {
        return ResponseEntity.ok(service.updateBudgetFunding(request));
    }

    @DeleteMapping("/{budgetFundingId}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_DELETE')")
    @Operation(summary = "Delete a budget funding", description = "Deletes a budget funding by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Budget funding deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Budget funding not found")
    })
    public ResponseEntity<Void> deleteBudgetFundingById(
            @Parameter(description = "Budget Funding ID") @PathVariable("budgetFundingId") Long budgetFundingId) {
        service.deleteBudgetFundingById(budgetFundingId);
        return ResponseEntity.noContent().build();
    }
}
