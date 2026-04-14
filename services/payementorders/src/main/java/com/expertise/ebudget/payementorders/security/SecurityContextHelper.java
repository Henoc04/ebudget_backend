package com.expertise.ebudget.payementorders.security;

import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

/**
 * Helper class to access security context information populated by TenantContextFilter.
 *
 * The TenantContextFilter extracts security information from HTTP headers
 * (injected by the API Gateway) and stores it in the custom SecurityContextHolder.
 */
@Slf4j
@Component
public class SecurityContextHelper {

    /**
     * Get the current security context.
     */
    public Optional<SecurityContext> getContext() {
        SecurityContext context = SecurityContextHolder.getContext();
        return Optional.ofNullable(context);
    }

    /**
     * Get the current user's ID.
     */
    public Optional<String> getCurrentUserId() {
        return getContext().map(SecurityContext::getUserId);
    }

    /**
     * Get the current user's ID or return "system" if not authenticated.
     */
    public String getCurrentUserIdOrDefault() {
        return getCurrentUserId().orElse("system");
    }

    /**
     * Get the current user's ID as Long.
     */
    public Long getUserId() {
        return getContext()
            .map(SecurityContext::getUserId)
            .map(id -> {
                try {
                    return Long.parseLong(id);
                } catch (NumberFormatException e) {
                    log.warn("Cannot parse user ID as Long: {}", id);
                    return null;
                }
            })
            .orElse(null);
    }

    /**
     * Get the current username.
     */
    public Optional<String> getCurrentUsername() {
        return getContext().map(SecurityContext::getUsername);
    }

    /**
     * Get the current username or return "system" if not authenticated.
     */
    public String getCurrentUsernameOrDefault() {
        return getCurrentUsername().orElse("system");
    }

    /**
     * Get the current user's email.
     */
    public Optional<String> getCurrentUserEmail() {
        return getContext().map(SecurityContext::getEmail);
    }

    /**
     * Get the current user's full name.
     */
    public Optional<String> getCurrentUserFullName() {
        return getContext().map(SecurityContext::getFullName);
    }

    /**
     * Get the current user's tenant/center ID.
     */
    public Optional<Long> getCurrentTenantId() {
        return getContext().map(SecurityContext::getTenantId);
    }

    /**
     * Get the current user's roles.
     */
    public Set<String> getRoles() {
        return getContext()
            .map(SecurityContext::getRoles)
            .orElse(Set.of());
    }

    /**
     * Get the current user's permissions.
     */
    public Set<String> getPermissions() {
        return getContext()
            .map(SecurityContext::getPermissions)
            .orElse(Set.of());
    }

    /**
     * Get the current user's accessible center IDs.
     */
    public Set<Long> getAccessibleCenterIds() {
        return getContext()
            .map(SecurityContext::getAccessibleCenterIds)
            .orElse(Set.of());
    }

    /**
     * Check if the user is authenticated.
     */
    public boolean isAuthenticated() {
        return getContext().isPresent() && getContext().get().getUserId() != null;
    }

    /**
     * Check if the user has a specific role.
     */
    public boolean hasRole(String role) {
        return getRoles().contains(role);
    }

    /**
     * Check if the user has any of the specified roles.
     */
    public boolean hasAnyRole(String... roles) {
        Set<String> userRoles = getRoles();
        for (String role : roles) {
            if (userRoles.contains(role)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Check if the user has a specific permission.
     */
    public boolean hasPermission(String permission) {
        return getPermissions().contains(permission);
    }

    /**
     * Check if the user has any of the specified permissions.
     */
    public boolean hasAnyPermission(String... permissions) {
        Set<String> userPermissions = getPermissions();
        for (String permission : permissions) {
            if (userPermissions.contains(permission)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Check if the user can access a specific center.
     */
    public boolean canAccessCenter(Long centerId) {
        if (centerId == null) {
            return false;
        }

        // Admins can access all centers
        if (hasAnyRole("ADMIN", "SUPER_ADMIN")) {
            return true;
        }

        // Check if center is in accessible centers
        return getAccessibleCenterIds().contains(centerId);
    }
}
