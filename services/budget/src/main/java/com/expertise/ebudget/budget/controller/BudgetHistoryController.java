package com.expertise.ebudget.budget.controller;

import com.expertise.ebudget.budget.entity.history.BudgetHistoryResponse;
import com.expertise.ebudget.budget.entity.history.BudgetSnapshot;
import com.expertise.ebudget.budget.service.BudgetHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/budgets/{budgetId}/history")
@RequiredArgsConstructor
@Tag(name = "Budget History", description = "Budget history and versioning API")
public class BudgetHistoryController {

    private final BudgetHistoryService historyService;

    @GetMapping
    @Operation(summary = "Get budget history", description = "Retrieves the complete history of modifications for a budget")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "History retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Budget not found")
    })
    public ResponseEntity<List<BudgetHistoryResponse>> getHistory(
            @Parameter(description = "Budget ID") @PathVariable Long budgetId) {
        return ResponseEntity.ok(historyService.getHistoryByBudgetId(budgetId));
    }

    @GetMapping("/paginated")
    @Operation(summary = "Get paginated budget history", description = "Retrieves paginated history of modifications for a budget")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paginated history retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Budget not found")
    })
    public ResponseEntity<Page<BudgetHistoryResponse>> getHistoryPaginated(
            @Parameter(description = "Budget ID") @PathVariable Long budgetId,
            @Parameter(description = "Page number (0-indexed)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(historyService.getHistoryByBudgetIdPaginated(budgetId, pageable));
    }

    @GetMapping("/version/{version}")
    @Operation(summary = "Get specific version", description = "Retrieves a specific version of the budget history")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Version retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Budget or version not found")
    })
    public ResponseEntity<BudgetHistoryResponse> getVersion(
            @Parameter(description = "Budget ID") @PathVariable Long budgetId,
            @Parameter(description = "Version number") @PathVariable Integer version) {
        return ResponseEntity.ok(historyService.getHistoryByVersion(budgetId, version));
    }

    @GetMapping("/compare")
    @Operation(summary = "Compare two versions", description = "Compares two versions of the budget history")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Comparison retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Budget or versions not found")
    })
    public ResponseEntity<Map<String, BudgetSnapshot>> compareVersions(
            @Parameter(description = "Budget ID") @PathVariable Long budgetId,
            @Parameter(description = "First version to compare") @RequestParam Integer version1,
            @Parameter(description = "Second version to compare") @RequestParam Integer version2) {
        return ResponseEntity.ok(historyService.compareVersions(budgetId, version1, version2));
    }

    @PostMapping("/restore/{version}")
    @Operation(summary = "Restore a version", description = "Restores the budget to a previous version")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Budget restored successfully"),
            @ApiResponse(responseCode = "404", description = "Budget or version not found")
    })
    public ResponseEntity<BudgetHistoryResponse> restoreVersion(
            @Parameter(description = "Budget ID") @PathVariable Long budgetId,
            @Parameter(description = "Version number to restore") @PathVariable Integer version,
            @Parameter(description = "Business comment for the restoration") @RequestParam(required = false) String businessComment) {
        return ResponseEntity.ok(historyService.restoreVersion(budgetId, version, businessComment));
    }

    @GetMapping("/count")
    @Operation(summary = "Get history count", description = "Returns the number of history entries for a budget")
    @ApiResponse(responseCode = "200", description = "Count retrieved successfully")
    public ResponseEntity<Long> getHistoryCount(
            @Parameter(description = "Budget ID") @PathVariable Long budgetId) {
        return ResponseEntity.ok(historyService.getHistoryCount(budgetId));
    }
}
