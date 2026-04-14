package com.expertise.ebudget.budget.service.security;

import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Service to manage role-based permissions.
 * Maps roles to their allowed permissions.
 */
@Slf4j
@Service
public class PermissionService {

    /**
     * Role-Permission mapping
     * Defines which permissions each role has
     */
    private static final Map<String, Set<String>> ROLE_PERMISSIONS = new HashMap<>();

    static {
        // ADMIN - Full access to all resources
        ROLE_PERMISSIONS.put("ADMIN", Set.of(
            // Budget permissions
            "BUDGET_CREATE", "BUDGET_READ", "BUDGET_UPDATE", "BUDGET_DELETE",
            "BUDGET_APPROVE", "BUDGET_REJECT",
            // Center permissions
            "CENTER_CREATE", "CENTER_READ", "CENTER_UPDATE", "CENTER_DELETE",
            // Order permissions
            "ORDER_CREATE", "ORDER_READ", "ORDER_UPDATE", "ORDER_DELETE",
            // Supplier permissions
            "SUPPLIER_CREATE", "SUPPLIER_READ", "SUPPLIER_UPDATE", "SUPPLIER_DELETE",
            // User management
            "USER_MANAGE"
        ));

        // MANAGER - Can approve budgets and manage orders
        ROLE_PERMISSIONS.put("MANAGER", Set.of(
            "BUDGET_CREATE", "BUDGET_READ", "BUDGET_UPDATE",
            "BUDGET_APPROVE", "BUDGET_REJECT",
            "CENTER_READ",
            "ORDER_CREATE", "ORDER_READ", "ORDER_UPDATE",
            "SUPPLIER_READ"
        ));

        // ACCOUNTANT - Can create and manage budgets and orders
        ROLE_PERMISSIONS.put("ACCOUNTANT", Set.of(
            "BUDGET_CREATE", "BUDGET_READ", "BUDGET_UPDATE",
            "CENTER_READ",
            "ORDER_CREATE", "ORDER_READ", "ORDER_UPDATE",
            "SUPPLIER_CREATE", "SUPPLIER_READ", "SUPPLIER_UPDATE"
        ));

        // VIEWER - Read-only access
        ROLE_PERMISSIONS.put("VIEWER", Set.of(
            "BUDGET_READ",
            "CENTER_READ",
            "ORDER_READ",
            "SUPPLIER_READ"
        ));
    }

    /**
     * Check if current user has a specific permission
     */
    public boolean hasPermission(String permission) {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            log.warn("No security context found when checking permission: {}", permission);
            return false;
        }

        return hasPermission(context, permission);
    }

    /**
     * Check if a specific context has a permission
     */
    public boolean hasPermission(SecurityContext context, String permission) {
        if (context == null || permission == null) {
            return false;
        }

        // Check if user has permission through their roles
        Set<String> userRoles = context.getRoles();
        if (userRoles == null || userRoles.isEmpty()) {
            log.debug("User {} has no roles", context.getUsername());
            return false;
        }

        // Check each role for the permission
        for (String role : userRoles) {
            Set<String> permissions = ROLE_PERMISSIONS.get(role);
            if (permissions != null && permissions.contains(permission)) {
                log.debug("User {} has permission {} through role {}",
                    context.getUsername(), permission, role);
                return true;
            }
        }

        log.debug("User {} does not have permission {}", context.getUsername(), permission);
        return false;
    }

    /**
     * Check if current user has any of the specified permissions
     */
    public boolean hasAnyPermission(String... permissions) {
        if (permissions == null || permissions.length == 0) {
            return false;
        }

        for (String permission : permissions) {
            if (hasPermission(permission)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Check if current user has all specified permissions
     */
    public boolean hasAllPermissions(String... permissions) {
        if (permissions == null || permissions.length == 0) {
            return true;
        }

        for (String permission : permissions) {
            if (!hasPermission(permission)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Get all permissions for the current user
     */
    public Set<String> getCurrentUserPermissions() {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            return Set.of();
        }

        Set<String> permissions = new java.util.HashSet<>();
        Set<String> userRoles = context.getRoles();

        if (userRoles != null) {
            for (String role : userRoles) {
                Set<String> rolePermissions = ROLE_PERMISSIONS.get(role);
                if (rolePermissions != null) {
                    permissions.addAll(rolePermissions);
                }
            }
        }

        return permissions;
    }

    /**
     * Get permissions for a specific role
     */
    public Set<String> getPermissionsForRole(String role) {
        return ROLE_PERMISSIONS.getOrDefault(role, Set.of());
    }
}
