package com.expertise.ebudget.budget.controller;

import com.expertise.ebudget.budget.entity.nomenclature.NomenclatureRequest;
import com.expertise.ebudget.budget.entity.nomenclature.NomenclatureResponse;
import com.expertise.ebudget.budget.service.NomenclatureService;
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
@RequestMapping("/api/v1/nomenclatures")
@Tag(name = "Nomenclatures", description = "Nomenclature management API")
@PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ')")
public class NomenclatureController {

    private final NomenclatureService service;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_CREATE')")
    @Operation(summary = "Create a nomenclature", description = "Creates a new nomenclature")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Nomenclature created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public ResponseEntity<Long> createNomenclature(@RequestBody @Valid NomenclatureRequest request) {
        return ResponseEntity.ok(service.createNomenclature(request));
    }

    @GetMapping
    @Operation(summary = "Get all nomenclatures", description = "Retrieves a list of all nomenclatures")
    @ApiResponse(responseCode = "200", description = "List of nomenclatures retrieved successfully")
    public ResponseEntity<List<NomenclatureResponse>> getAllNomenclatures() {
        return ResponseEntity.ok(service.getAllNomenclatures());
    }

    @GetMapping("/{nomenclatureId}")
    @Operation(summary = "Get nomenclature by ID", description = "Retrieves a specific nomenclature by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Nomenclature found"),
            @ApiResponse(responseCode = "404", description = "Nomenclature not found")
    })
    public ResponseEntity<NomenclatureResponse> getNomenclatureById(
            @Parameter(description = "Nomenclature ID") @PathVariable("nomenclatureId") Long nomenclatureId) {
        return ResponseEntity.ok(service.getNomenclatureById(nomenclatureId));
    }

    @PutMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE')")
    @Operation(summary = "Update a nomenclature", description = "Updates an existing nomenclature")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Nomenclature updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "404", description = "Nomenclature not found")
    })
    public ResponseEntity<NomenclatureResponse> updateNomenclature(@RequestBody @Valid NomenclatureRequest request) {
        return ResponseEntity.ok(service.updateNomenclature(request));
    }

    @DeleteMapping("/{nomenclatureId}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_DELETE')")
    @Operation(summary = "Delete a nomenclature", description = "Deletes a nomenclature by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Nomenclature deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Nomenclature not found")
    })
    public ResponseEntity<Void> deleteNomenclatureById(
            @Parameter(description = "Nomenclature ID") @PathVariable("nomenclatureId") Long nomenclatureId) {
        service.deleteNomenclatureById(nomenclatureId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/category/{categoryId}")
    @Operation(summary = "Get nomenclatures by category", description = "Retrieves all nomenclatures for a specific category")
    @ApiResponse(responseCode = "200", description = "List of nomenclatures retrieved successfully")
    public ResponseEntity<List<NomenclatureResponse>> getNomenclaturesByCategory(
            @Parameter(description = "Category ID") @PathVariable("categoryId") Long categoryId) {
        return ResponseEntity.ok(service.getNomenclaturesByCategory(categoryId));
    }
}
