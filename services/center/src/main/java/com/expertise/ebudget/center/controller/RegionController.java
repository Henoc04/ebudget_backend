package com.expertise.ebudget.center.controller;

import com.expertise.ebudget.center.entity.RegionRequest;
import com.expertise.ebudget.center.entity.RegionResponse;
import com.expertise.ebudget.center.service.RegionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api/v1/regions")
@Tag(name = "Régions", description = "Gestion des régions")
public class RegionController {

    private final RegionService service;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.canManageRegions()")
    @Operation(summary = "Créer une région")
    public ResponseEntity<Long> createRegion(@RequestBody @Valid RegionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createRegion(request));
    }

    @GetMapping
    @Operation(summary = "Lister toutes les régions")
    public ResponseEntity<List<RegionResponse>> getAllRegions() {
        return ResponseEntity.ok(service.getAllRegions());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtenir une région par ID")
    public ResponseEntity<RegionResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getRegionById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permissionEvaluator.canManageRegions()")
    @Operation(summary = "Modifier une région")
    public ResponseEntity<RegionResponse> update(
            @PathVariable Long id,
            @RequestBody @Valid RegionRequest request) {
        return ResponseEntity.ok(service.updateRegion(id, request));
    }

    @PatchMapping("/{id}/manager")
    @PreAuthorize("@permissionEvaluator.canManageRegions()")
    @Operation(summary = "Assigner un régisseur à une région")
    public ResponseEntity<RegionResponse> assignManager(
            @PathVariable Long id,
            @RequestParam Long managerId) {
        return ResponseEntity.ok(service.assignManager(id, managerId));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permissionEvaluator.canManageRegions()")
    @Operation(summary = "Supprimer une région")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.deleteRegion(id);
        return ResponseEntity.noContent().build();
    }
}