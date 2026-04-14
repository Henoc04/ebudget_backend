package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.budget.Budget;
import com.expertise.ebudget.budget.entity.budgetFunding.BudgetFunding;
import com.expertise.ebudget.budget.entity.center.CenterClient;
import com.expertise.ebudget.budget.entity.recipe.Recipe;
import com.expertise.ebudget.budget.entity.recipe.RecipeAndBudgetFundingResponse;
import com.expertise.ebudget.budget.entity.recipe.RecipeRequest;
import com.expertise.ebudget.budget.entity.recipe.RecipeResponse;
import com.expertise.ebudget.budget.entity.recipe.RecipeStatus;
import com.expertise.ebudget.budget.entity.user.NotificationClient;
import com.expertise.ebudget.budget.entity.user.NotificationRequest;
import com.expertise.ebudget.budget.entity.user.UserClient;
import com.expertise.ebudget.budget.exception.ResourceNotFoundException;
import com.expertise.ebudget.budget.mapper.RecipeMapper;
import com.expertise.ebudget.budget.repository.BudgetFundingRepository;
import com.expertise.ebudget.budget.repository.BudgetRepository;
import com.expertise.ebudget.budget.repository.RecipeRepository;
import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@AllArgsConstructor
public class RecipeService {

    private static final Logger log = LoggerFactory.getLogger(RecipeService.class);

    /** Transitions autorisées : statut courant → statuts suivants autorisés */
    private static final Map<RecipeStatus, Set<RecipeStatus>> VALID_TRANSITIONS = Map.of(
            RecipeStatus.EN_ATTENTE_PAIEMENT, EnumSet.of(RecipeStatus.EN_ATTENTE_STAS, RecipeStatus.PAIEMENT_CONSTATE),
            RecipeStatus.EN_ATTENTE_STAS,     EnumSet.of(RecipeStatus.VALIDEE_STAS, RecipeStatus.EN_ATTENTE_PAIEMENT),
            RecipeStatus.VALIDEE_STAS,        EnumSet.of(RecipeStatus.EN_ATTENTE_CHEF, RecipeStatus.PAIEMENT_CONSTATE),
            RecipeStatus.EN_ATTENTE_CHEF,     EnumSet.of(RecipeStatus.VALIDEE_CHEF, RecipeStatus.VALIDEE_STAS),
            RecipeStatus.VALIDEE_CHEF,        EnumSet.of(RecipeStatus.PREVISIONNEL),
            RecipeStatus.PREVISIONNEL,        EnumSet.of(RecipeStatus.PAIEMENT_CONSTATE),
            RecipeStatus.PAIEMENT_CONSTATE,   Set.<RecipeStatus>of()
    );

    private final RecipeRepository repository;
    private final BudgetRepository budgetRepository;
    private final BudgetFundingRepository budgetFundingRepository;
    private final CenterClient centerClient;
    private final UserClient userClient;
    private final NotificationClient notificationClient;
    private final RecipeMapper mapper;

    // ─────────────────────────────────────────────────────────────────
    // CRUD de base
    // ─────────────────────────────────────────────────────────────────

    @Transactional
    public Long createRecipe(@Valid RecipeRequest request) {
        log.info("Création recette '{}' pour BudgetFunding#{}", request.name(), request.budgetFundingId());
        var budgetFunding = findBudgetFundingById(request.budgetFundingId());
        Long id = repository.save(mapper.toRecipe(budgetFunding, request)).getId();
        log.info("Recette créée avec ID: {}", id);
        return id;
    }

    @Transactional(readOnly = true)
    public List<RecipeResponse> getAllRecipes() {
        return repository.findAll().stream().map(mapper::fromRecipe).toList();
    }

    @Transactional(readOnly = true)
    public RecipeResponse getRecipeById(Long recipeId) {
        return mapper.fromRecipe(findRecipeById(recipeId));
    }

    @Transactional(readOnly = true)
    public List<RecipeAndBudgetFundingResponse> getRecipesAndBudgetFundingByBudget(Long budgetId) {
        findBudgetById(budgetId);
        return repository.findRecipesAndBudgetFundingByBudget(budgetId);
    }

    @Transactional
    public RecipeResponse updateRecipe(@Valid RecipeRequest request) {
        log.info("Mise à jour recette#{}", request.id());
        var recipe = findRecipeById(request.id());
        if (recipe.getStatus() != RecipeStatus.PREVISIONNEL && recipe.getStatus() != RecipeStatus.EN_ATTENTE_PAIEMENT) {
            throw new AccessDeniedException("Seule une recette en état initial peut être modifiée");
        }
        recipe.setName(request.name());
        recipe.setPlafond(request.plafond());
        recipe.setScorePercentage(request.scorePercentage());
        // Recalcule le montant si plafond/score sont fournis
        if (request.plafond() != null && request.scorePercentage() != null) {
            recipe.setAmount(request.plafond()
                    .multiply(request.scorePercentage())
                    .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP));
        } else if (request.amount() != null) {
            recipe.setAmount(request.amount());
        }
        return mapper.fromRecipe(repository.save(recipe));
    }

    // ─────────────────────────────────────────────────────────────────
    // Workflow FBP
    // ─────────────────────────────────────────────────────────────────

    /**
     * Étape 1 → 2 : Gestionnaire soumet la facture prévisionnelle à la STAS avec une note.
     */
    @Transactional
    public RecipeResponse submitToStas(Long recipeId, String note) {
        var recipe = findAndValidateTransition(recipeId, RecipeStatus.EN_ATTENTE_STAS);
        recipe.setStatus(RecipeStatus.EN_ATTENTE_STAS);
        recipe.setSubmittedAtStas(LocalDateTime.now());
        recipe.setNote(note);
        log.info("Recette#{} soumise à la STAS avec note", recipeId);
        var saved = repository.save(recipe);
        sendNotificationsByRole("STAS", getCurrentUsername(),
                "Nouvelle recette à valider",
                String.format("La recette '%s' est en attente de validation STAS.", recipe.getName()),
                "INFO");
        return mapper.fromRecipe(saved);
    }

    /**
     * Étape 2 → 3 : La STAS valide la facture.
     */
    @Transactional
    public RecipeResponse validateByStas(Long recipeId) {
        var recipe = findAndValidateTransition(recipeId, RecipeStatus.VALIDEE_STAS);
        String actor = getCurrentUsername();
        recipe.setStatus(RecipeStatus.VALIDEE_STAS);
        recipe.setValidatedAtStas(LocalDateTime.now());
        recipe.setValidatedByStas(actor);
        log.info("Recette#{} validée par STAS ({})", recipeId, actor);
        var saved = repository.save(recipe);
        sendNotificationsByCenter(recipe, actor,
                "Recette validée par STAS",
                String.format("La recette '%s' a été validée par STAS et peut être transmise au chef de centre.", recipe.getName()),
                "SUCCESS");
        return mapper.fromRecipe(saved);
    }

    /**
     * Étape 3 → 4 : Gestionnaire transmet au Chef de centre.
     */
    @Transactional
    public RecipeResponse submitToChef(Long recipeId) {
        var recipe = findAndValidateTransition(recipeId, RecipeStatus.EN_ATTENTE_CHEF);
        recipe.setStatus(RecipeStatus.EN_ATTENTE_CHEF);
        recipe.setSubmittedAtChef(LocalDateTime.now());
        log.info("Recette#{} transmise au Chef de centre", recipeId);
        var saved = repository.save(recipe);
        sendNotificationsByRole("CHEF_CENTRE", getCurrentUsername(),
                "Nouvelle recette à valider",
                String.format("La recette '%s' est en attente de validation du chef de centre.", recipe.getName()),
                "INFO");
        return mapper.fromRecipe(saved);
    }

    /**
     * Étape 4 → 5 : Chef de centre valide — passe en prévisionnelle avant paiement.
     */
    @Transactional
    public RecipeResponse validateByChef(Long recipeId) {
        var recipe = findAndValidateTransition(recipeId, RecipeStatus.VALIDEE_CHEF);
        String actor = getCurrentUsername();
        recipe.setStatus(RecipeStatus.PREVISIONNEL);
        recipe.setValidatedAtChef(LocalDateTime.now());
        recipe.setValidatedByChef(actor);
        log.info("Recette#{} validée par Chef de centre ({}), en attente de paiement", recipeId, actor);
        var saved = repository.save(recipe);
        sendNotificationsByCenter(recipe, actor,
                "Recette approuvée — paiement attendu",
                String.format("La recette '%s' a été approuvée par le chef de centre et est en attente de constatation de paiement.", recipe.getName()),
                "SUCCESS");
        return mapper.fromRecipe(saved);
    }

    /**
     * Étape 5 → 6 : Régisseur constate le paiement bancaire.
     * Met à jour le solde bancaire du centre (+montant recette).
     */
    @Transactional
    public RecipeResponse notifyPayment(Long recipeId) {
        var recipe = findAndValidateTransition(recipeId, RecipeStatus.PAIEMENT_CONSTATE);

        var budgetFunding = findBudgetFundingById(recipe.getBudgetFunding().getId());
        var center = centerClient.findById(budgetFunding.getBudget().getCenterId())
                .orElseThrow(() -> new ResourceNotFoundException("Center", budgetFunding.getBudget().getCenterId()));

        // Mise à jour du solde bancaire du centre
        var newBalance = center.amount().add(recipe.getAmount());
        centerClient.updateBalance(budgetFunding.getBudget().getCenterId(), newBalance);

        // Mise à jour du BudgetFunding
        budgetFunding.setAmount(budgetFunding.getAmount().add(recipe.getAmount()));
        budgetFundingRepository.save(budgetFunding);

        recipe.setStatus(RecipeStatus.PAIEMENT_CONSTATE);
        recipe.setNotifiedAt(LocalDateTime.now());
        recipe.setPaymentDate(LocalDateTime.now());

        log.info("Recette#{} : paiement constaté, solde centre#{} mis à jour (+{})",
                recipeId, budgetFunding.getBudget().getCenterId(), recipe.getAmount());
        var saved = repository.save(recipe);
        sendNotificationsByCenter(recipe, getCurrentUsername(),
                "Paiement constaté",
                String.format("Le paiement de la recette '%s' a été constaté. Solde du centre mis à jour (+%s).", recipe.getName(), recipe.getAmount()),
                "SUCCESS");
        return mapper.fromRecipe(saved);
    }

    /**
     * Rejet STAS → retour EN_ATTENTE_PAIEMENT.
     */
    @Transactional
    public RecipeResponse rejectByStas(Long recipeId, String motif) {
        var recipe = findAndValidateTransition(recipeId, RecipeStatus.EN_ATTENTE_PAIEMENT);
        recipe.setStatus(RecipeStatus.EN_ATTENTE_PAIEMENT);
        recipe.setValidatedByStas(null);
        recipe.setValidatedAtStas(null);
        log.info("Recette#{} rejetée par STAS. Motif: {}", recipeId, motif);
        var saved = repository.save(recipe);
        sendNotificationsByCenter(recipe, getCurrentUsername(),
                "Recette rejetée par STAS",
                String.format("La recette '%s' a été rejetée par STAS. Motif : %s", recipe.getName(), motif),
                "WARNING");
        return mapper.fromRecipe(saved);
    }

    /**
     * Rejet Chef de centre → retour VALIDEE_STAS.
     */
    @Transactional
    public RecipeResponse rejectByChef(Long recipeId, String motif) {
        var recipe = findAndValidateTransition(recipeId, RecipeStatus.VALIDEE_STAS);
        recipe.setStatus(RecipeStatus.VALIDEE_STAS);
        recipe.setValidatedByChef(null);
        recipe.setValidatedAtChef(null);
        log.info("Recette#{} rejetée par Chef de centre. Motif: {}", recipeId, motif);
        var saved = repository.save(recipe);
        sendNotificationsByCenter(recipe, getCurrentUsername(),
                "Recette rejetée par le chef de centre",
                String.format("La recette '%s' a été rejetée par le chef de centre. Motif : %s", recipe.getName(), motif),
                "WARNING");
        return mapper.fromRecipe(saved);
    }

    /**
     * Validation directe (sources non-FBP) : PREVISIONNEL → PAIEMENT_CONSTATE.
     * Met à jour le solde bancaire du centre (+montant recette).
     */
    @Transactional
    public RecipeResponse validateSimple(Long recipeId) {
        var recipe = findAndValidateTransition(recipeId, RecipeStatus.PAIEMENT_CONSTATE);

        var budgetFunding = findBudgetFundingById(recipe.getBudgetFunding().getId());
        var center = centerClient.findById(budgetFunding.getBudget().getCenterId())
                .orElseThrow(() -> new ResourceNotFoundException("Center", budgetFunding.getBudget().getCenterId()));

        // Mise à jour du solde bancaire du centre
        var newBalance = center.amount().add(recipe.getAmount());
        centerClient.updateBalance(budgetFunding.getBudget().getCenterId(), newBalance);

        // Mise à jour du BudgetFunding
        budgetFunding.setAmount(budgetFunding.getAmount().add(recipe.getAmount()));
        budgetFundingRepository.save(budgetFunding);

        recipe.setStatus(RecipeStatus.PAIEMENT_CONSTATE);
        recipe.setPaymentDate(LocalDateTime.now());

        log.info("Recette#{} validée directement (hors FBP), solde centre#{} mis à jour (+{})",
                recipeId, budgetFunding.getBudget().getCenterId(), recipe.getAmount());
        return mapper.fromRecipe(repository.save(recipe));
    }

    /**
     * Rétrocompatibilité : ancienne méthode confirmRecipe → délègue à notifyPayment.
     */
    @Transactional
    public RecipeResponse confirmRecipe(Long recipeId) {
        return notifyPayment(recipeId);
    }

    @Transactional
    public void deleteRecipeById(Long recipeId) {
        var recipe = findRecipeById(recipeId);
        if (recipe.getStatus() != RecipeStatus.PREVISIONNEL && recipe.getStatus() != RecipeStatus.EN_ATTENTE_PAIEMENT) {
            throw new AccessDeniedException("Seule une recette en état initial peut être supprimée");
        }
        repository.deleteById(recipeId);
        log.info("Recette#{} supprimée", recipeId);
    }

    // ─────────────────────────────────────────────────────────────────
    // Méthodes privées
    // ─────────────────────────────────────────────────────────────────

    private Recipe findAndValidateTransition(Long recipeId, RecipeStatus targetStatus) {
        var recipe = findRecipeById(recipeId);
        Set<RecipeStatus> allowed = VALID_TRANSITIONS.getOrDefault(recipe.getStatus(), EnumSet.noneOf(RecipeStatus.class));
        if (!allowed.contains(targetStatus)) {
            throw new IllegalStateException(String.format(
                    "Transition invalide : %s → %s", recipe.getStatus(), targetStatus));
        }
        return recipe;
    }

    private String getCurrentUsername() {
        SecurityContext ctx = SecurityContextHolder.getContext();
        return ctx != null ? ctx.getUsername() : "system";
    }

    private Recipe findRecipeById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recipe", id));
    }

    private BudgetFunding findBudgetFundingById(Long id) {
        return budgetFundingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("BudgetFunding", id));
    }

    private Budget findBudgetById(Long id) {
        return budgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Budget", id));
    }

    private void sendNotificationsByCenter(Recipe recipe, String actor, String title, String message, String type) {
        try {
            if (recipe.getBudgetFunding() == null) return;
            var bf = findBudgetFundingById(recipe.getBudgetFunding().getId());
            Long centerId = bf.getBudget() != null ? bf.getBudget().getCenterId() : null;
            if (centerId == null) return;
            var users = userClient.getUsersByCenter(centerId);
            if (users == null) return;
            users.stream()
                 .filter(u -> u != null && u.getUsername() != null && !u.getUsername().equals(actor))
                 .forEach(u -> notificationClient.createNotification(
                     NotificationRequest.builder()
                         .recipientUsername(u.getUsername())
                         .title(title)
                         .message(message)
                         .type(type)
                         .category("RECIPE")
                         .link("/recettes")
                         .build()
                 ));
        } catch (Exception e) {
            log.warn("Failed to send center notifications for recipe {}: {}", recipe.getId(), e.getMessage());
        }
    }

    private void sendNotificationsByRole(String roleName, String actor, String title, String message, String type) {
        try {
            var users = userClient.getUsersByRole(roleName);
            if (users == null) return;
            users.stream()
                 .filter(u -> u != null && u.getUsername() != null && !u.getUsername().equals(actor))
                 .forEach(u -> notificationClient.createNotification(
                     NotificationRequest.builder()
                         .recipientUsername(u.getUsername())
                         .title(title)
                         .message(message)
                         .type(type)
                         .category("RECIPE")
                         .link("/recettes")
                         .build()
                 ));
        } catch (Exception e) {
            log.warn("Failed to send role-based notifications for role {}: {}", roleName, e.getMessage());
        }
    }
}
