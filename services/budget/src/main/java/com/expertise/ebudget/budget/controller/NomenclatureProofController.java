package com.expertise.ebudget.budget.controller;

import com.expertise.ebudget.budget.entity.proof.NomenclatureProofRequest;
import com.expertise.ebudget.budget.entity.proof.NomenclatureProofResponse;
import com.expertise.ebudget.budget.service.NomenclatureProofService;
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
@RequestMapping("/api/v1/proofs")
@Tag(name = "Nomenclature Proofs", description = "Nomenclature proof management API")
@PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ')")
public class NomenclatureProofController {

    private final NomenclatureProofService service;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_CREATE')")
    @Operation(summary = "Create a nomenclature proof", description = "Creates a new nomenclature proof document")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proof created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public ResponseEntity<Long> createNomenclatureProof(@RequestBody @Valid NomenclatureProofRequest request) {
        return ResponseEntity.ok(service.createNomenclatureProof(request));
    }

    @GetMapping
    @Operation(summary = "Get all nomenclature proofs", description = "Retrieves a list of all nomenclature proofs")
    @ApiResponse(responseCode = "200", description = "List of proofs retrieved successfully")
    public ResponseEntity<List<NomenclatureProofResponse>> getAllNomenclatureProofs() {
        return ResponseEntity.ok(service.getAllNomenclatureProofs());
    }

    @GetMapping("/{nomenclatureProofId}")
    @Operation(summary = "Get proof by ID", description = "Retrieves a specific nomenclature proof by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proof found"),
            @ApiResponse(responseCode = "404", description = "Proof not found")
    })
    public ResponseEntity<NomenclatureProofResponse> getNomenclatureProofById(
            @Parameter(description = "Nomenclature Proof ID") @PathVariable("nomenclatureProofId") Long nomenclatureProofId) {
        return ResponseEntity.ok(service.getNomenclatureProofById(nomenclatureProofId));
    }

    @PutMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE')")
    @Operation(summary = "Update a nomenclature proof", description = "Updates an existing nomenclature proof")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Proof updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "404", description = "Proof not found")
    })
    public ResponseEntity<NomenclatureProofResponse> updateNomenclatureProof(@RequestBody @Valid NomenclatureProofRequest request) {
        return ResponseEntity.ok(service.updateNomenclatureProof(request));
    }

    @DeleteMapping("/{nomenclatureProofId}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_DELETE')")
    @Operation(summary = "Delete a nomenclature proof", description = "Deletes a nomenclature proof by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Proof deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Proof not found")
    })
    public ResponseEntity<Void> deleteNomenclatureProofById(
            @Parameter(description = "Nomenclature Proof ID") @PathVariable("nomenclatureProofId") Long nomenclatureProofId) {
        service.deleteNomenclatureProofById(nomenclatureProofId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/by-nomenclature/{nomenclatureId}")
    @Operation(summary = "Get proofs by nomenclature", description = "Retrieves all proofs associated with a specific nomenclature")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of proofs retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Nomenclature not found")
    })
    public ResponseEntity<List<NomenclatureProofResponse>> getProofsByNomenclatureId(
            @Parameter(description = "Nomenclature ID") @PathVariable("nomenclatureId") Long nomenclatureId) {
        return ResponseEntity.ok(service.getProofsByNomenclatureId(nomenclatureId));
    }
}
