package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.activity.ActivityResponse;
import com.expertise.ebudget.budget.entity.budget.*;
import com.expertise.ebudget.budget.entity.center.CenterClient;
import com.expertise.ebudget.budget.entity.center.CenterResponse;
import com.expertise.ebudget.budget.entity.user.NotificationClient;
import com.expertise.ebudget.budget.entity.user.NotificationRequest;
import com.expertise.ebudget.budget.entity.user.UserClient;
import com.expertise.ebudget.budget.entity.history.BudgetActionType;
import com.expertise.ebudget.budget.exception.ResourceNotFoundException;
import com.expertise.ebudget.budget.mapper.ActivityMapper;
import com.expertise.ebudget.budget.mapper.BudgetMapper;
import com.expertise.ebudget.budget.repository.ActivityRepository;
import com.expertise.ebudget.budget.repository.BudgetRepository;
import com.expertise.ebudget.common.security.annotation.Auditable;
import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@AllArgsConstructor
@Service
public class BudgetService {

    private static final Logger log = LoggerFactory.getLogger(BudgetService.class);
    private static final String BUDGET_RESOURCE = "Budget";
    private static final String NO_SECURITY_CONTEXT = "No security context found";

    private final BudgetRepository repository;
    private final ActivityRepository activityRepository;
    private final CenterClient centerClient;
    private final BudgetMapper mapper;
    private final ActivityMapper activityMapper;
    private final BudgetHistoryService historyService;
    private final BudgetAuditService auditService;
    private final UserClient userClient;
    private final NotificationClient notificationClient;

    private static final Map<BudgetStatus, Set<BudgetStatus>> VALID_TRANSITIONS = Map.ofEntries(
            Map.entry(BudgetStatus.DRAFT,                    Set.of(BudgetStatus.SUBMITTED)),
            Map.entry(BudgetStatus.SUBMITTED,                Set.of(BudgetStatus.CORRECTION_REQUESTED, BudgetStatus.AUTHORIZED)),
            Map.entry(BudgetStatus.CORRECTION_REQUESTED,     Set.of(BudgetStatus.CORRECTED)),
            Map.entry(BudgetStatus.CORRECTED,                Set.of(BudgetStatus.AUTHORIZED, BudgetStatus.CORRECTION_REQUESTED)),
            Map.entry(BudgetStatus.AUTHORIZED,               Set.of(BudgetStatus.PENDING_FINAL_VALIDATION)),
            Map.entry(BudgetStatus.PENDING_FINAL_VALIDATION, Set.of(BudgetStatus.VALIDATED, BudgetStatus.CORRECTION_REQUESTED)),
            Map.entry(BudgetStatus.VALIDATED,                Set.of()),
            // Legacy transitions kept for backward compatibility
            Map.entry(BudgetStatus.APPROVED,                 Set.of(BudgetStatus.DRAFT)),
            Map.entry(BudgetStatus.REJECTED,                 Set.of(BudgetStatus.DRAFT))
    );

    @Auditable(action = "CREATE", resource = "BUDGET", logRequest = true, description = "Create a new budget")
    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "Budgets",        allEntries = true),
        @CacheEvict(value = "BudgetsByCenter", allEntries = true)
    })
    public Long createBudget(@Valid BudgetRequest request) {
        log.info("Creating budget for center ID: {}", request.centerId());
        centerClient.findById(request.centerId())
                .orElseThrow(() -> new ResourceNotFoundException("Center", request.centerId()));
        Long budgetId = repository.save(mapper.toBudget(request)).getId();
        SecurityContext context = SecurityContextHolder.getContext();
        String actor = context != null ? context.getUsername() : "system";
        auditService.log(budgetId, null, BudgetStatus.DRAFT, actor, "Création du budget");
        log.info("Budget created with ID: {}", budgetId);
        return budgetId;
    }

    @Cacheable("Budgets")
    @Transactional(readOnly = true)
    public List<BudgetResponse> getAllBudgets() {
        log.info("Fetching all budgets");
        SecurityContext context = SecurityContextHolder.getContext();

        if (context == null) {
            log.warn(NO_SECURITY_CONTEXT);
            return List.of();
        }

        List<Budget> budgets = repository.findAll();
        budgets = filterBudgetsByAccess(context, budgets);

        return budgets.stream()
                .map(mapper::fromBudget)
                .toList();
    }

    @Cacheable(value = "BudgetById", key = "#budgetId")
    @Transactional(readOnly = true)
    public BudgetResponse getBudgetById(Long budgetId) {
        log.debug("Fetching budget with ID: {}", budgetId);
        SecurityContext context = SecurityContextHolder.getContext();

        Budget budget = repository.findById(budgetId)
                .orElseThrow(() -> new ResourceNotFoundException(BUDGET_RESOURCE, budgetId));

        if (context != null && !canAccessBudget(context, budget)) {
            log.warn("User {} denied access to budget {}", context.getUsername(), budgetId);
            throw new AccessDeniedException("You don't have access to this budget");
        }

        return mapper.fromBudget(budget);
    }

    @Transactional
    @Auditable(action = "UPDATE", resource = "BUDGET", logRequest = true, description = "Update existing budget")
    @Caching(evict = {
        @CacheEvict(value = "Budgets",         allEntries = true),
        @CacheEvict(value = "BudgetById",      key = "#request.id()"),
        @CacheEvict(value = "BudgetsByCenter", allEntries = true)
    })
    public BudgetResponse updateBudget(@Valid BudgetRequest request) {
        log.info("Updating budget with ID: {}", request.id());
        SecurityContext context = SecurityContextHolder.getContext();

        var budget = repository.findById(request.id())
                .orElseThrow(() -> new ResourceNotFoundException(BUDGET_RESOURCE, request.id()));

        if (context != null && !canAccessBudget(context, budget)) {
            log.warn("User {} denied access to update budget {}", context.getUsername(), request.id());
            throw new AccessDeniedException("You don't have access to modify this budget");
        }

        if (budget.getStatus() == BudgetStatus.APPROVED) {
            historyService.recordHistoryBeforeModification(budget, BudgetActionType.MODIFICATION, request.businessComment());
        }

        budget.setYear(request.year());
        budget.setCenterId(request.centerId());
        budget.setDescription(request.description());

        repository.save(budget);
        log.info("Budget updated successfully: {}", request.id());
        return mapper.fromBudget(budget);
    }

    @Transactional
    @Auditable(action = "DELETE", resource = "BUDGET", description = "Delete budget")
    @Caching(evict = {
        @CacheEvict(value = "Budgets",         allEntries = true),
        @CacheEvict(value = "BudgetById",      key = "#budgetId"),
        @CacheEvict(value = "BudgetsByCenter", allEntries = true)
    })
    public void deleteBudgetById(Long budgetId) {
        log.info("Deleting budget with ID: {}", budgetId);
        SecurityContext context = SecurityContextHolder.getContext();

        var budget = repository.findById(budgetId)
                .orElseThrow(() -> new ResourceNotFoundException(BUDGET_RESOURCE, budgetId));

        if (context != null && !canAccessBudget(context, budget)) {
            log.warn("User {} denied access to delete budget {}", context.getUsername(), budgetId);
            throw new AccessDeniedException("You don't have access to delete this budget");
        }

        repository.deleteById(budget.getId());
        log.info("Budget deleted successfully: {}", budgetId);
    }

    @Cacheable(value = "BudgetsByCenter", key = "#centerId")
    @Transactional(readOnly = true)
    public List<BudgetResponse> getBudgetByCenterId(Long centerId) {
        log.debug("Fetching budgets for center ID: {}", centerId);
        SecurityContext context = SecurityContextHolder.getContext();

        if (context == null) {
            log.warn(NO_SECURITY_CONTEXT);
            return List.of();
        }

        List<Budget> budgets = repository.findBudgetsByCenterId(centerId);
        budgets = filterBudgetsByAccess(context, budgets);

        return budgets.stream()
                .map(mapper::fromBudget)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> getBudgetByYear(Integer year) {
        log.debug("Fetching budgets for year: {}", year);
        SecurityContext context = SecurityContextHolder.getContext();

        if (context == null) {
            log.warn(NO_SECURITY_CONTEXT);
            return List.of();
        }

        List<Budget> budgets = repository.findBudgetsByYear(year);
        budgets = filterBudgetsByAccess(context, budgets);

        return budgets.stream()
                .map(mapper::fromBudget)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> getActivitiesByBudget(Long budgetId) {
        log.debug("Fetching activities for budget ID: {}", budgetId);
        repository.findById(budgetId)
                .orElseThrow(() -> new ResourceNotFoundException(BUDGET_RESOURCE, budgetId));
        return activityRepository.findByBudgetId(budgetId).stream()
                .map(activityMapper::fromActivity)
                .toList();
    }

    @Transactional
    @Auditable(action = "STATUS_CHANGE", resource = "BUDGET", logRequest = true, description = "Change budget status")
    public BudgetResponse changeBudgetStatus(Long budgetId, BudgetStatusChangeRequest request) {
        log.info("Changing status of budget {} to {}", budgetId, request.newStatus());
        SecurityContext context = SecurityContextHolder.getContext();

        Budget budget = repository.findById(budgetId)
                .orElseThrow(() -> new ResourceNotFoundException(BUDGET_RESOURCE, budgetId));

        if (context != null && !canAccessBudget(context, budget)) {
            log.warn("User {} denied access to change status of budget {}", context.getUsername(), budgetId);
            throw new AccessDeniedException("You don't have access to modify this budget");
        }

        BudgetStatus currentStatus = budget.getStatus();
        BudgetStatus newStatus = request.newStatus();
        String actor = context != null ? context.getUsername() : "system";

        validateStatusTransition(currentStatus, newStatus);

        switch (newStatus) {
            case SUBMITTED -> budget.setSubmittedAt(LocalDateTime.now());
            case CORRECTION_REQUESTED -> {
                budget.setCorrectionComment(request.businessComment());
                budget.setCorrectionRequestedBy(actor);
                budget.setCorrectionRequestedAt(LocalDateTime.now());
            }
            case CORRECTED -> {
                // Les observations restent sur le budget pour que le régisseur
                // puisse les consulter lors de la vérification des corrections.
                // Elles seront remplacées par un nouveau cycle de correction si besoin.
            }
            case VALIDATED, APPROVED -> {
                budget.setValidatedAt(LocalDateTime.now());
                budget.setValidatedBy(actor);
            }
            default -> { /* no extra fields */ }
        }

        if (newStatus == BudgetStatus.APPROVED) {
            budget.setStatus(newStatus);
            repository.save(budget);
            historyService.recordHistory(budget, BudgetActionType.STATUS_CHANGE,
                    "Initial validation. " + (request.businessComment() != null ? request.businessComment() : ""));
        } else {
            if (currentStatus == BudgetStatus.APPROVED) {
                historyService.recordHistoryBeforeModification(budget, BudgetActionType.STATUS_CHANGE,
                        "Status changed to " + newStatus + ". " + (request.businessComment() != null ? request.businessComment() : ""));
            }
            budget.setStatus(newStatus);
            repository.save(budget);
        }

        auditService.log(budgetId, currentStatus, newStatus, actor, request.businessComment());
        log.info("Budget {} status changed from {} to {} by {}", budgetId, currentStatus, newStatus, actor);

        sendBudgetStatusNotifications(budget, newStatus, actor);

        return mapper.fromBudget(budget);
    }

    private void sendBudgetStatusNotifications(Budget budget, BudgetStatus newStatus, String actor) {
        try {
            String title = "Budget #" + budget.getId() + " — statut mis à jour";
            String message = buildStatusMessage(newStatus, actor);
            String link = "/budgetdetail/" + budget.getId();

            var users = userClient.getUsersByCenter(budget.getCenterId());
            if (users != null) {
                users.stream()
                     .filter(u -> u != null && u.getUsername() != null && !u.getUsername().equals(actor))
                     .forEach(u -> notificationClient.createNotification(
                         NotificationRequest.builder()
                             .recipientUsername(u.getUsername())
                             .title(title)
                             .message(message)
                             .type(newStatus == BudgetStatus.CORRECTION_REQUESTED || newStatus == BudgetStatus.REJECTED ? "WARNING" : "SUCCESS")
                             .category("BUDGET")
                             .link(link)
                             .build()
                     ));
            }
        } catch (Exception e) {
            log.warn("Failed to send budget status notifications for budget {}: {}", budget.getId(), e.getMessage());
        }
    }

    private String buildStatusMessage(BudgetStatus status, String actor) {
        return switch (status) {
            case SUBMITTED           -> "Le budget a été soumis par " + actor + " et attend validation.";
            case AUTHORIZED          -> "Le budget a été autorisé par " + actor + ".";
            case CORRECTION_REQUESTED -> "Des corrections ont été demandées par " + actor + ".";
            case CORRECTED           -> "Le budget a été corrigé et soumis à nouveau.";
            case VALIDATED           -> "Le budget a été validé par " + actor + ".";
            case APPROVED            -> "Le budget a été approuvé par " + actor + ".";
            case REJECTED            -> "Le budget a été rejeté par " + actor + ".";
            default                  -> "Le statut du budget a été mis à jour par " + actor + ".";
        };
    }

    private void validateStatusTransition(BudgetStatus from, BudgetStatus to) {
        Set<BudgetStatus> allowedTransitions = VALID_TRANSITIONS.get(from);
        if (allowedTransitions == null || !allowedTransitions.contains(to)) {
            throw new IllegalStateException(
                    String.format("Invalid status transition from %s to %s", from, to)
            );
        }
    }

    @Transactional(readOnly = true)
    public List<BudgetAuditLog> getAuditTrail(Long budgetId) {
        return auditService.getAuditTrail(budgetId);
    }

    @Transactional(readOnly = true)
    public Budget getBudgetEntityById(Long budgetId) {
        return repository.findById(budgetId)
                .orElseThrow(() -> new ResourceNotFoundException(BUDGET_RESOURCE, budgetId));
    }

    // ============== Helper methods for access control ==============

    private List<Budget> filterBudgetsByAccess(SecurityContext context, List<Budget> budgets) {
        if (context.hasRole("SUPER_ADMIN")) {
            log.debug("SUPER_ADMIN user {} - returning all budgets", context.getUsername());
            return budgets;
        }

        Set<Long> accessibleCenterIds = getAccessibleCenterIds(context);
        if (accessibleCenterIds.isEmpty()) {
            log.warn("User {} has no accessible centers", context.getUsername());
            return List.of();
        }

        List<Budget> filteredBudgets = budgets.stream()
                .filter(budget -> accessibleCenterIds.contains(budget.getCenterId()))
                .toList();

        log.debug("Filtered budgets for user {}: {} budgets accessible out of {}",
                context.getUsername(), filteredBudgets.size(), budgets.size());

        return filteredBudgets;
    }

    private boolean canAccessBudget(SecurityContext context, Budget budget) {
        if (context == null) {
            return false;
        }
        if (context.hasRole("SUPER_ADMIN")) {
            return true;
        }
        Set<Long> accessibleCenterIds = getAccessibleCenterIds(context);
        return accessibleCenterIds.contains(budget.getCenterId());
    }

    private Set<Long> getAccessibleCenterIds(SecurityContext context) {
        if (context.hasRole("ADMIN")) {
            List<CenterResponse> centers = centerClient.getAllCenters();
            return centers.stream()
                    .map(CenterResponse::id)
                    .collect(Collectors.toSet());
        } else {
            Set<Long> assignedCenterIds = context.getAccessibleCenterIds();
            return assignedCenterIds != null ? assignedCenterIds : Set.of();
        }
    }
}