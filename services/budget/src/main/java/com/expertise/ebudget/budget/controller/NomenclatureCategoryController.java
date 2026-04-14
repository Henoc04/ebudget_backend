package com.expertise.ebudget.budget.controller;

import com.expertise.ebudget.budget.entity.nomenclature.NomenclatureCategoryRequest;
import com.expertise.ebudget.budget.entity.nomenclature.NomenclatureCategoryResponse;
import com.expertise.ebudget.budget.service.NomenclatureCategoryService;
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
@RequestMapping("/api/v1/nomenclatures/categories")
@Tag(name = "Nomenclature Categories", description = "Nomenclature category management API")
@PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ')")
public class NomenclatureCategoryController {

    private final NomenclatureCategoryService service;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_CREATE')")
    @Operation(summary = "Create a nomenclature category", description = "Creates a new nomenclature category")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Category created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public ResponseEntity<Long> createNomenclatureCategory(@RequestBody @Valid NomenclatureCategoryRequest request) {
        return ResponseEntity.ok(service.createNomenclatureCategory(request));
    }

    @GetMapping
    @Operation(summary = "Get all nomenclature categories", description = "Retrieves a list of all nomenclature categories")
    @ApiResponse(responseCode = "200", description = "List of categories retrieved successfully")
    public ResponseEntity<List<NomenclatureCategoryResponse>> getAllNomenclatureCategories() {
        return ResponseEntity.ok(service.getAllNomenclatureCategories());
    }

    @GetMapping("/{categoryId}")
    @Operation(summary = "Get category by ID", description = "Retrieves a specific nomenclature category by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Category found"),
            @ApiResponse(responseCode = "404", description = "Category not found")
    })
    public ResponseEntity<NomenclatureCategoryResponse> getNomenclatureCategoryById(
            @Parameter(description = "Category ID") @PathVariable("categoryId") Long categoryId) {
        return ResponseEntity.ok(service.getNomenclatureCategoryById(categoryId));
    }

    @PutMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE')")
    @Operation(summary = "Update a nomenclature category", description = "Updates an existing nomenclature category")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Category updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "404", description = "Category not found")
    })
    public ResponseEntity<NomenclatureCategoryResponse> updateNomenclatureCategory(@RequestBody @Valid NomenclatureCategoryRequest request) {
        return ResponseEntity.ok(service.updateNomenclatureCategory(request));
    }

    @DeleteMapping("/{categoryId}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_DELETE')")
    @Operation(summary = "Delete a nomenclature category", description = "Deletes a nomenclature category by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Category deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Category not found")
    })
    public ResponseEntity<Void> deleteNomenclatureCategoryById(
            @Parameter(description = "Category ID") @PathVariable("categoryId") Long categoryId) {
        service.deleteNomenclatureCategoryById(categoryId);
        return ResponseEntity.noContent().build();
    }
}
