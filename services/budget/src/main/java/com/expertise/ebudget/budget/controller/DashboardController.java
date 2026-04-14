package com.expertise.ebudget.budget.controller;

import com.expertise.ebudget.budget.entity.dashboard.DashboardStatsResponse;
import com.expertise.ebudget.budget.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@AllArgsConstructor
@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard", description = "Aggregated financial statistics for the dashboard")
public class DashboardController {

    private final DashboardService service;

    @GetMapping("/stats")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ')")
    @Operation(
            summary = "Get dashboard statistics",
            description = "Returns aggregated budget, recipe (FBP), and center balance statistics for the current user"
    )
    @ApiResponse(responseCode = "200", description = "Statistics retrieved successfully")
    public ResponseEntity<DashboardStatsResponse> getStats() {
        return ResponseEntity.ok(service.getStats());
    }
}
