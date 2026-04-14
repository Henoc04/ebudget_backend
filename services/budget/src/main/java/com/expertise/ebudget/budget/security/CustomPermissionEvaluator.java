package com.expertise.ebudget.budget.security;

import com.expertise.ebudget.budget.repository.BudgetRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Custom Permission Evaluator for Budget Service.
 *
 * This evaluator checks permissions based on the security context
 * populated by the TenantContextFilter from Gateway-injected headers.
 */
@Slf4j
@Component("permissionEvaluator")
public class CustomPermissionEvaluator {

    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_SUPER_ADMIN = "SUPER_ADMIN";

    private final SecurityContextHelper securityContextHelper;
    private final BudgetRepository budgetRepository;

    public CustomPermissionEvaluator(SecurityContextHelper securityContextHelper, BudgetRepository budgetRepository) {
        this.securityContextHelper = securityContextHelper;
        this.budgetRepository = budgetRepository;
    }

    /**
     * Check if the current user has the specified permission.
     *
     * @param permission The permission to check (e.g., "BUDGET_READ", "BUDGET_WRITE")
     * @return true if the user has the permission, false otherwise
     */
    public boolean hasPermission(String permission) {
        try {
            // ADMIN and SUPER_ADMIN have all permissions
            if (hasAnyRole(ROLE_ADMIN, ROLE_SUPER_ADMIN)) {
                log.debug("Permission check: user={} has ADMIN role, granting permission={}",
                         securityContextHelper.getUserId(), permission);
                return true;
            }

            // Get permissions from security context (populated by TenantContextFilter from Gateway headers)
            var permissions = securityContextHelper.getPermissions();

            if (permissions == null || permissions.isEmpty()) {
                log.debug("User {} has no explicit permissions, checking role-based permissions",
                         securityContextHelper.getUserId());
                // Fallback: derive permissions from roles
                return hasPermissionFromRole(permission);
            }

            boolean hasPermission = permissions.contains(permission);

            log.debug("Permission check: user={}, permission={}, result={}",
                     securityContextHelper.getUserId(), permission, hasPermission);

            return hasPermission;
        } catch (Exception e) {
            log.error("Error checking permission: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * Derive permission from role when explicit permissions are not available.
     */
    private boolean hasPermissionFromRole(String permission) {
        boolean isRead = permission.endsWith("_READ");
        boolean isCreate = permission.endsWith("_CREATE");
        boolean isUpdate = permission.endsWith("_UPDATE");
        boolean isApprove = permission.endsWith("_APPROVE");

        // REGISSEUR: read + approve only (cannot create/update budgets)
        if (hasAnyRole("REGISSEUR") && (isRead || isApprove)) {
            return true;
        }
        // CHEF_CENTRE and STAS: read + approve (legacy roles)
        if (hasAnyRole("CHEF_CENTRE", "STAS") && (isRead || isApprove)) {
            return true;
        }
        // MANAGER: read, create, update
        if (hasAnyRole("MANAGER") && (isRead || isCreate || isUpdate)) {
            return true;
        }
        // GESTIONNAIRE: read, create, update
        if (hasAnyRole("GESTIONNAIRE") && (isRead || isCreate || isUpdate)) {
            return true;
        }
        // ACCOUNTANT and USER: read only
        return hasAnyRole("ACCOUNTANT", "USER") && isRead;
    }

    /**
     * Check if the current user can access the specified center.
     *
     * @param centerId The center ID to check access for
     * @return true if the user can access the center, false otherwise
     */
    public boolean canAccessCenter(Long centerId) {
        try {
            if (centerId == null) {
                log.warn("Center ID is null");
                return false;
            }

            // Get accessible centers from security context
            var accessibleCenters = securityContextHelper.getAccessibleCenterIds();

            // If no centers assigned, deny access
            if (accessibleCenters == null || accessibleCenters.isEmpty()) {
                log.debug("User {} has no accessible centers", securityContextHelper.getUserId());
                // Allow if user has ADMIN role
                return hasAnyRole(ROLE_ADMIN, ROLE_SUPER_ADMIN);
            }

            boolean canAccess = accessibleCenters.contains(centerId);

            log.debug("Center access check: user={}, centerId={}, result={}",
                     securityContextHelper.getUserId(), centerId, canAccess);

            return canAccess || hasAnyRole(ROLE_ADMIN, ROLE_SUPER_ADMIN);
        } catch (Exception e) {
            log.error("Error checking center access: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * Check if the current user can access the specified budget.
     * This is a simplified version - you may want to load the budget and check its center.
     *
     * @param budgetId The budget ID to check access for
     * @return true if the user can access the budget, false otherwise
     */
    public boolean canAccessBudget(Long budgetId) {
        try {
            if (budgetId == null) {
                log.warn("Budget ID is null");
                return false;
            }

            if (hasAnyRole(ROLE_ADMIN, ROLE_SUPER_ADMIN)) {
                return true;
            }

            var budget = budgetRepository.findById(budgetId);
            if (budget.isEmpty()) {
                log.warn("Budget {} not found during access check", budgetId);
                return false;
            }

            Long centerId = budget.get().getCenterId();
            boolean canAccess = canAccessCenter(centerId);

            log.debug("Budget access check: user={}, budgetId={}, centerId={}, result={}",
                     securityContextHelper.getUserId(), budgetId, centerId, canAccess);

            return canAccess;
        } catch (Exception e) {
            log.error("Error checking budget access: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * Check if the current user can approve budgets.
     *
     * @return true if the user can approve budgets, false otherwise
     */
    public boolean canApproveBudgets() {
        try {
            boolean canApprove = hasPermission("BUDGET_APPROVE")
                    || hasAnyRole(ROLE_ADMIN, ROLE_SUPER_ADMIN, "REGISSEUR", "APPROVER");

            log.debug("Budget approval check: user={}, result={}",
                     securityContextHelper.getUserId(), canApprove);

            return canApprove;
        } catch (Exception e) {
            log.error("Error checking budget approval permission: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * Check if the current user has any of the specified roles.
     *
     * @param roles Roles to check
     * @return true if the user has at least one of the roles, false otherwise
     */
    public boolean hasAnyRole(String... roles) {
        try {
            var userRoles = securityContextHelper.getRoles();

            if (userRoles == null || userRoles.isEmpty()) {
                return false;
            }

            for (String role : roles) {
                if (userRoles.contains(role)) {
                    return true;
                }
            }

            return false;
        } catch (Exception e) {
            log.error("Error checking roles: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * Check if the current user has all of the specified roles.
     *
     * @param roles Roles to check
     * @return true if the user has all of the roles, false otherwise
     */
    public boolean hasAllRoles(String... roles) {
        try {
            var userRoles = securityContextHelper.getRoles();

            if (userRoles == null || userRoles.isEmpty()) {
                return false;
            }

            for (String role : roles) {
                if (!userRoles.contains(role)) {
                    return false;
                }
            }

            return true;
        } catch (Exception e) {
            log.error("Error checking roles: {}", e.getMessage(), e);
            return false;
        }
    }
}
