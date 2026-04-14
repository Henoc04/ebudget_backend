package com.expertise.ebudget.common.security.util;

import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import com.expertise.ebudget.common.security.exception.TenantAccessDeniedException;

/**
 * Utility methods for security operations
 */
public final class SecurityUtils {

    private SecurityUtils() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Verify that the current user can access the specified center
     *
     * @param centerId Center ID to check
     * @throws TenantAccessDeniedException if access is denied
     */
    public static void requireAccessToCenter(Long centerId) {
        SecurityContext context = SecurityContextHolder.requireContext();

        if (!context.canAccessCenter(centerId)) {
            throw TenantAccessDeniedException.forCenter(centerId, context.getUsername());
        }
    }

    /**
     * Verify that the current user has a specific role
     *
     * @param role Role to check
     * @throws SecurityException if user doesn't have the role
     */
    public static void requireRole(String role) {
        SecurityContext context = SecurityContextHolder.requireContext();

        if (!context.hasRole(role)) {
            throw new SecurityException(
                String.format("User '%s' does not have required role: %s", context.getUsername(), role)
            );
        }
    }

    /**
     * Verify that the current user has any of the specified roles
     *
     * @param roles Roles to check
     * @throws SecurityException if user doesn't have any of the roles
     */
    public static void requireAnyRole(String... roles) {
        SecurityContext context = SecurityContextHolder.requireContext();

        if (!context.hasAnyRole(roles)) {
            throw new SecurityException(
                String.format("User '%s' does not have any of required roles: %s",
                    context.getUsername(), String.join(", ", roles))
            );
        }
    }

    /**
     * Verify that the current user has a specific permission
     *
     * @param permission Permission to check
     * @throws SecurityException if user doesn't have the permission
     */
    public static void requirePermission(String permission) {
        SecurityContext context = SecurityContextHolder.requireContext();

        if (!context.hasPermission(permission)) {
            throw new SecurityException(
                String.format("User '%s' does not have required permission: %s",
                    context.getUsername(), permission)
            );
        }
    }

    /**
     * Check if current user is admin
     *
     * @return true if user has ADMIN role
     */
    public static boolean isAdmin() {
        SecurityContext context = SecurityContextHolder.getContext();
        return context != null && context.hasRole("ADMIN");
    }

    /**
     * Get current user identifier for logging/audit
     *
     * @return User identifier (userId or username or "anonymous")
     */
    public static String getCurrentUserIdentifier() {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            return "anonymous";
        }
        return context.getUsername() != null ? context.getUsername() : context.getUserId();
    }
}
