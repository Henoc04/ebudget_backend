package com.expertise.ebudget.budget.controller;

import com.expertise.ebudget.budget.entity.recipe.RecipeAndBudgetFundingResponse;
import com.expertise.ebudget.budget.entity.recipe.RecipeRequest;
import com.expertise.ebudget.budget.entity.recipe.RecipeResponse;
import com.expertise.ebudget.budget.service.RecipeService;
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
@RequestMapping("/api/v1/recipes")
@Tag(name = "Recipes", description = "Recipe management API")
@PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ')")
public class RecipeController {

    private final RecipeService service;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_CREATE')")
    @Operation(summary = "Create a recipe", description = "Creates a new recipe entry")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recipe created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public ResponseEntity<Long> createRecipe(@RequestBody @Valid RecipeRequest request) {
        return ResponseEntity.ok(service.createRecipe(request));
    }

    @GetMapping
    @Operation(summary = "Get all recipes", description = "Retrieves a list of all recipes")
    @ApiResponse(responseCode = "200", description = "List of recipes retrieved successfully")
    public ResponseEntity<List<RecipeResponse>> getAllRecipes() {
        return ResponseEntity.ok(service.getAllRecipes());
    }

    @GetMapping("/{recipeId}")
    @Operation(summary = "Get recipe by ID", description = "Retrieves a specific recipe by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recipe found"),
            @ApiResponse(responseCode = "404", description = "Recipe not found")
    })
    public ResponseEntity<RecipeResponse> getRecipeById(
            @Parameter(description = "Recipe ID") @PathVariable("recipeId") Long recipeId) {
        return ResponseEntity.ok(service.getRecipeById(recipeId));
    }

    @GetMapping("/budget/{budgetId}")
    @Operation(summary = "Get recipes by budget", description = "Retrieves all recipes and budget fundings for a specific budget")
    @ApiResponse(responseCode = "200", description = "List of recipes with budget fundings retrieved successfully")
    public ResponseEntity<List<RecipeAndBudgetFundingResponse>> getRecipesAndBudgetFundingByBudget(
            @Parameter(description = "Budget ID") @PathVariable("budgetId") Long budgetId) {
        return ResponseEntity.ok(service.getRecipesAndBudgetFundingByBudget(budgetId));
    }

    @PutMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE')")
    @Operation(summary = "Update a recipe", description = "Updates an existing recipe")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recipe updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "404", description = "Recipe not found")
    })
    public ResponseEntity<RecipeResponse> updateRecipe(@RequestBody @Valid RecipeRequest request) {
        return ResponseEntity.ok(service.updateRecipe(request));
    }

    // ── Workflow FBP ─────────────────────────────────────────────────

    @PatchMapping("/{recipeId}/submit-stas")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE')")
    @Operation(summary = "Soumettre à la STAS", description = "Étape 1→2 : Gestionnaire soumet la facture prévisionnelle à la STAS")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recette soumise à la STAS"),
            @ApiResponse(responseCode = "404", description = "Recette non trouvée"),
            @ApiResponse(responseCode = "400", description = "Transition invalide")
    })
    public ResponseEntity<RecipeResponse> submitToStas(
            @Parameter(description = "Recipe ID") @PathVariable("recipeId") Long recipeId,
            @Parameter(description = "Note du gestionnaire") @RequestParam(value = "note", required = false) String note) {
        return ResponseEntity.ok(service.submitToStas(recipeId, note));
    }

    @PatchMapping("/{recipeId}/validate-stas")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE')")
    @Operation(summary = "Valider par la STAS", description = "Étape 2→3 : La STAS valide la facture")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recette validée par la STAS"),
            @ApiResponse(responseCode = "404", description = "Recette non trouvée"),
            @ApiResponse(responseCode = "400", description = "Transition invalide")
    })
    public ResponseEntity<RecipeResponse> validateByStas(
            @Parameter(description = "Recipe ID") @PathVariable("recipeId") Long recipeId) {
        return ResponseEntity.ok(service.validateByStas(recipeId));
    }

    @PatchMapping("/{recipeId}/submit-chef")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE')")
    @Operation(summary = "Transmettre au Chef de centre", description = "Étape 3→4 : Gestionnaire transmet au Chef de centre")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recette transmise au Chef de centre"),
            @ApiResponse(responseCode = "404", description = "Recette non trouvée"),
            @ApiResponse(responseCode = "400", description = "Transition invalide")
    })
    public ResponseEntity<RecipeResponse> submitToChef(
            @Parameter(description = "Recipe ID") @PathVariable("recipeId") Long recipeId) {
        return ResponseEntity.ok(service.submitToChef(recipeId));
    }

    @PatchMapping("/{recipeId}/validate-chef")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_APPROVE')")
    @Operation(summary = "Valider par le Chef de centre", description = "Étape 4→5 : Chef de centre valide — mise en attente de paiement")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recette validée par le Chef de centre"),
            @ApiResponse(responseCode = "404", description = "Recette non trouvée"),
            @ApiResponse(responseCode = "400", description = "Transition invalide")
    })
    public ResponseEntity<RecipeResponse> validateByChef(
            @Parameter(description = "Recipe ID") @PathVariable("recipeId") Long recipeId) {
        return ResponseEntity.ok(service.validateByChef(recipeId));
    }

    @PatchMapping("/{recipeId}/notify-payment")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_APPROVE')")
    @Operation(summary = "Constater le paiement", description = "Étape 5→6 : Régisseur constate le paiement bancaire et met à jour le solde du centre")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paiement constaté, solde centre mis à jour"),
            @ApiResponse(responseCode = "404", description = "Recette non trouvée"),
            @ApiResponse(responseCode = "400", description = "Transition invalide")
    })
    public ResponseEntity<RecipeResponse> notifyPayment(
            @Parameter(description = "Recipe ID") @PathVariable("recipeId") Long recipeId) {
        return ResponseEntity.ok(service.notifyPayment(recipeId));
    }

    @PatchMapping("/{recipeId}/reject-stas")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_APPROVE')")
    @Operation(summary = "Rejeter par la STAS", description = "Étape 2→1 : La STAS rejette la facture, retour au statut PREVISIONNEL")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recette rejetée par la STAS"),
            @ApiResponse(responseCode = "404", description = "Recette non trouvée"),
            @ApiResponse(responseCode = "400", description = "Transition invalide")
    })
    public ResponseEntity<RecipeResponse> rejectByStas(
            @Parameter(description = "Recipe ID") @PathVariable("recipeId") Long recipeId,
            @Parameter(description = "Motif du rejet") @RequestParam(value = "motif", required = false) String motif) {
        return ResponseEntity.ok(service.rejectByStas(recipeId, motif));
    }

    @PatchMapping("/{recipeId}/reject-chef")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_APPROVE')")
    @Operation(summary = "Rejeter par le Chef de centre", description = "Étape 4→3 : Chef de centre rejette, retour au statut VALIDEE_STAS")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recette rejetée par le Chef de centre"),
            @ApiResponse(responseCode = "404", description = "Recette non trouvée"),
            @ApiResponse(responseCode = "400", description = "Transition invalide")
    })
    public ResponseEntity<RecipeResponse> rejectByChef(
            @Parameter(description = "Recipe ID") @PathVariable("recipeId") Long recipeId,
            @Parameter(description = "Motif du rejet") @RequestParam(value = "motif", required = false) String motif) {
        return ResponseEntity.ok(service.rejectByChef(recipeId, motif));
    }

    @PatchMapping("/{recipeId}/validate-simple")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE')")
    @Operation(summary = "Valider directement (hors FBP)", description = "Validation directe PREVISIONNEL → PAIEMENT_CONSTATE pour les sources non-FBP")
    public ResponseEntity<RecipeResponse> validateSimple(
            @Parameter(description = "Recipe ID") @PathVariable("recipeId") Long recipeId) {
        return ResponseEntity.ok(service.validateSimple(recipeId));
    }

    @PutMapping("/confirm/{recipeId}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_APPROVE')")
    @Operation(summary = "Confirm a recipe (deprecated)", description = "Rétrocompatibilité — délègue à notify-payment")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recipe confirmed successfully"),
            @ApiResponse(responseCode = "404", description = "Recipe not found")
    })
    public ResponseEntity<RecipeResponse> confirmRecipe(
            @Parameter(description = "Recipe ID") @PathVariable("recipeId") Long recipeId) {
        return ResponseEntity.ok(service.confirmRecipe(recipeId));
    }

    @DeleteMapping("/{recipeId}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_DELETE')")
    @Operation(summary = "Delete a recipe", description = "Deletes a recipe by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Recipe deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Recipe not found")
    })
    public ResponseEntity<Void> deleteRecipeById(
            @Parameter(description = "Recipe ID") @PathVariable("recipeId") Long recipeId) {
        service.deleteRecipeById(recipeId);
        return ResponseEntity.noContent().build();
    }
}
