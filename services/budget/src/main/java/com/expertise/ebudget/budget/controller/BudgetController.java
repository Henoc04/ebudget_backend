package com.expertise.ebudget.budget.controller;

import com.expertise.ebudget.budget.entity.activity.ActivityResponse;
import com.expertise.ebudget.budget.entity.budget.BudgetAuditLog;
import com.expertise.ebudget.budget.entity.budget.BudgetRequest;
import com.expertise.ebudget.budget.entity.budget.BudgetResponse;
import com.expertise.ebudget.budget.entity.budget.BudgetStatus;
import com.expertise.ebudget.budget.entity.budget.BudgetStatusChangeRequest;
import com.expertise.ebudget.budget.service.BudgetDocumentService;
import com.expertise.ebudget.budget.service.BudgetExportService;
import com.expertise.ebudget.budget.service.BudgetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/v1/budgets")
@Tag(name = "Budget", description = "Budget management API")
public class BudgetController {

    private final BudgetService service;
    private final BudgetExportService exportService;
    private final BudgetDocumentService documentService;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_CREATE') and " +
                  "@permissionEvaluator.canAccessCenter(#request.centerId())")
    @Operation(summary = "Create a new budget")
    @ApiResponse(responseCode = "200", description = "Budget created successfully")
    @ApiResponse(responseCode = "400", description = "Invalid request data")
    @ApiResponse(responseCode = "404", description = "Center not found")
    public ResponseEntity<Long> createBudget(@RequestBody @Valid BudgetRequest request) {
        return ResponseEntity.ok(service.createBudget(request));
    }

    @GetMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ')")
    @Operation(summary = "Get all budgets")
    @ApiResponse(responseCode = "200", description = "List of budgets retrieved successfully")
    public ResponseEntity<List<BudgetResponse>> getAllBudgets() {
        return ResponseEntity.ok(service.getAllBudgets());
    }

    @GetMapping("/{budgetId}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ') and " +
                  "@permissionEvaluator.canAccessBudget(#budgetId)")
    @Operation(summary = "Get budget by ID")
    @ApiResponse(responseCode = "200", description = "Budget found")
    @ApiResponse(responseCode = "404", description = "Budget not found")
    public ResponseEntity<BudgetResponse> getBudgetById(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId) {
        return ResponseEntity.ok(service.getBudgetById(budgetId));
    }

    @PutMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE') and " +
                  "@permissionEvaluator.canAccessCenter(#request.centerId())")
    @Operation(summary = "Update a budget")
    @ApiResponse(responseCode = "200", description = "Budget updated successfully")
    @ApiResponse(responseCode = "400", description = "Invalid request data")
    @ApiResponse(responseCode = "404", description = "Budget not found")
    public ResponseEntity<BudgetResponse> updateBudget(@RequestBody @Valid BudgetRequest request) {
        return ResponseEntity.ok(service.updateBudget(request));
    }

    @DeleteMapping("/{budgetId}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_DELETE') and " +
                  "@permissionEvaluator.canAccessBudget(#budgetId)")
    @Operation(summary = "Delete a budget")
    @ApiResponse(responseCode = "204", description = "Budget deleted successfully")
    @ApiResponse(responseCode = "404", description = "Budget not found")
    public ResponseEntity<Void> deleteBudgetById(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId) {
        service.deleteBudgetById(budgetId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/center/{centerId}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ') and " +
                  "@permissionEvaluator.canAccessCenter(#centerId)")
    @Operation(summary = "Get budgets by center")
    @ApiResponse(responseCode = "200", description = "List of budgets retrieved successfully")
    public ResponseEntity<List<BudgetResponse>> getBudgetByCenterId(
            @Parameter(description = "Center ID") @PathVariable("centerId") Long centerId) {
        return ResponseEntity.ok(service.getBudgetByCenterId(centerId));
    }

    @GetMapping("/year/{year}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ')")
    @Operation(summary = "Get budgets by year")
    @ApiResponse(responseCode = "200", description = "List of budgets retrieved successfully")
    public ResponseEntity<List<BudgetResponse>> getBudgetByYear(
            @Parameter(description = "Budget year") @PathVariable("year") Integer year) {
        return ResponseEntity.ok(service.getBudgetByYear(year));
    }

    @GetMapping("/{budgetId}/activities")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ') and " +
                  "@permissionEvaluator.canAccessBudget(#budgetId)")
    @Operation(summary = "Get activities by budget")
    @ApiResponse(responseCode = "200", description = "List of activities retrieved successfully")
    @ApiResponse(responseCode = "404", description = "Budget not found")
    public ResponseEntity<List<ActivityResponse>> getActivitiesByBudget(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId) {
        return ResponseEntity.ok(service.getActivitiesByBudget(budgetId));
    }

    @PatchMapping("/{budgetId}/status")
    @PreAuthorize("(@permissionEvaluator.hasPermission('BUDGET_UPDATE') or " +
                  " @permissionEvaluator.canApproveBudgets()) and " +
                  "@permissionEvaluator.canAccessBudget(#budgetId)")
    @Operation(summary = "Change budget status",
               description = "Valid transitions: DRAFT→SUBMITTED, SUBMITTED→CORRECTION_REQUESTED/PENDING_FINAL_VALIDATION, " +
                             "CORRECTION_REQUESTED→CORRECTED, CORRECTED→PENDING_FINAL_VALIDATION, " +
                             "PENDING_FINAL_VALIDATION→VALIDATED/CORRECTION_REQUESTED")
    @ApiResponse(responseCode = "200", description = "Status changed successfully")
    @ApiResponse(responseCode = "400", description = "Invalid status transition")
    @ApiResponse(responseCode = "404", description = "Budget not found")
    public ResponseEntity<BudgetResponse> changeBudgetStatus(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId,
            @RequestBody @Valid BudgetStatusChangeRequest request) {
        return ResponseEntity.ok(service.changeBudgetStatus(budgetId, request));
    }

    @PutMapping("/{budgetId}/status")
    @PreAuthorize("(@permissionEvaluator.hasPermission('BUDGET_UPDATE') or " +
                  " @permissionEvaluator.canApproveBudgets()) and " +
                  "@permissionEvaluator.canAccessBudget(#budgetId)")
    @Operation(summary = "Change budget status (via query param)")
    @ApiResponse(responseCode = "200", description = "Status changed successfully")
    @ApiResponse(responseCode = "400", description = "Invalid status transition")
    @ApiResponse(responseCode = "404", description = "Budget not found")
    public ResponseEntity<BudgetResponse> changeBudgetStatusPut(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId,
            @Parameter(description = "New status") @RequestParam("status") BudgetStatus status,
            @Parameter(description = "Business comment") @RequestParam(value = "comment", required = false) String comment) {
        return ResponseEntity.ok(service.changeBudgetStatus(budgetId, new BudgetStatusChangeRequest(status, comment)));
    }

    @GetMapping("/{budgetId}/audit")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ') and " +
                  "@permissionEvaluator.canAccessBudget(#budgetId)")
    @Operation(summary = "Get budget audit trail", description = "Returns the full workflow audit log for a budget")
    @ApiResponse(responseCode = "200", description = "Audit trail retrieved successfully")
    @ApiResponse(responseCode = "404", description = "Budget not found")
    public ResponseEntity<List<BudgetAuditLog>> getAuditTrail(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId) {
        return ResponseEntity.ok(service.getAuditTrail(budgetId));
    }

    @GetMapping("/{budgetId}/export/excel")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ') and " +
                  "@permissionEvaluator.canAccessBudget(#budgetId)")
    @Operation(summary = "Export budget to Excel")
    @ApiResponse(responseCode = "200", description = "Excel file generated successfully")
    @ApiResponse(responseCode = "404", description = "Budget not found")
    public ResponseEntity<byte[]> exportBudgetToExcel(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId) throws IOException {
        byte[] excelContent = exportService.exportBudgetToExcel(budgetId);
        BudgetResponse budget = service.getBudgetById(budgetId);
        String filename = String.format("budget_%d_%d.xlsx", budget.year(), budgetId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDispositionFormData("attachment", filename);
        headers.setCacheControl("must-revalidate, post-check=0, pre-check=0");
        return ResponseEntity.ok().headers(headers).body(excelContent);
    }

    @GetMapping("/{budgetId}/export/html")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ') and " +
                  "@permissionEvaluator.canAccessBudget(#budgetId)")
    @Operation(summary = "Export budget to printable HTML")
    @ApiResponse(responseCode = "200", description = "HTML page generated successfully")
    @ApiResponse(responseCode = "404", description = "Budget not found")
    public ResponseEntity<byte[]> exportBudgetToHtml(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId) {
        byte[] content = exportService.exportBudgetToHtml(budgetId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_HTML);
        return ResponseEntity.ok().headers(headers).body(content);
    }

    @PostMapping("/{budgetId}/document")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE') and " +
                  "@permissionEvaluator.canAccessBudget(#budgetId)")
    @Operation(summary = "Upload signed budget document")
    @ApiResponse(responseCode = "200", description = "Document uploaded successfully")
    @ApiResponse(responseCode = "400", description = "Invalid file type or size")
    @ApiResponse(responseCode = "404", description = "Budget not found")
    public ResponseEntity<Void> uploadSignedDocument(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId,
            @RequestParam("file") MultipartFile file) throws IOException {
        documentService.uploadSignedDocument(budgetId, file);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{budgetId}/document")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ') and " +
                  "@permissionEvaluator.canAccessBudget(#budgetId)")
    @Operation(summary = "Download signed budget document")
    @ApiResponse(responseCode = "200", description = "Document downloaded successfully")
    @ApiResponse(responseCode = "404", description = "Budget or document not found")
    public ResponseEntity<Resource> downloadSignedDocument(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId) throws MalformedURLException {
        Resource resource = documentService.downloadSignedDocument(budgetId);
        BudgetResponse budget = service.getBudgetById(budgetId);
        String filename = budget.signedDocumentName() != null
                ? budget.signedDocumentName()
                : "budget_" + budgetId + "_signed";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDispositionFormData("attachment", filename);
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok().headers(headers).body(resource);
    }
}