package com.expertise.ebudget.common.security.context;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

/**
 * Thread-safe security context that holds user authentication and authorization information
 * for the current request scope.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityContext implements Serializable {

    /**
     * User ID from JWT token
     */
    private String userId;

    /**
     * Username (sub claim from JWT)
     */
    private String username;

    /**
     * User's email
     */
    private String email;

    /**
     * User's full name
     */
    private String fullName;

    /**
     * Primary tenant/center ID for this user
     */
    private Long tenantId;

    /**
     * Region ID for regional admin scoping
     */
    private Long regionId;

    /**
     * List of center IDs this user has access to
     */
    @Builder.Default
    private Set<Long> accessibleCenterIds = new HashSet<>();

    /**
     * Roles assigned to the user
     */
    @Builder.Default
    private Set<String> roles = new HashSet<>();

    /**
     * Permissions assigned to the user
     */
    @Builder.Default
    private Set<String> permissions = new HashSet<>();

    /**
     * Check if user has a specific role
     */
    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }

    /**
     * Check if user has any of the specified roles
     */
    public boolean hasAnyRole(String... roles) {
        if (this.roles == null || roles == null) {
            return false;
        }
        for (String role : roles) {
            if (this.roles.contains(role)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Check if user has all specified roles
     */
    public boolean hasAllRoles(String... roles) {
        if (this.roles == null || roles == null) {
            return false;
        }
        for (String role : roles) {
            if (!this.roles.contains(role)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Check if user has a specific permission
     */
    public boolean hasPermission(String permission) {
        return permissions != null && permissions.contains(permission);
    }

    /**
     * Check if user can access a specific center
     */
    public boolean canAccessCenter(Long centerId) {
        if (centerId == null) {
            return false;
        }
        // Admin can access all centers
        if (hasRole("ADMIN")) {
            return true;
        }
        // Check if center is in accessible list
        return accessibleCenterIds != null && accessibleCenterIds.contains(centerId);
    }

    /**
     * Add a role to the context
     */
    public void addRole(String role) {
        if (roles == null) {
            roles = new HashSet<>();
        }
        roles.add(role);
    }

    /**
     * Add a permission to the context
     */
    public void addPermission(String permission) {
        if (permissions == null) {
            permissions = new HashSet<>();
        }
        permissions.add(permission);
    }

    /**
     * Add an accessible center
     */
    public void addAccessibleCenter(Long centerId) {
        if (accessibleCenterIds == null) {
            accessibleCenterIds = new HashSet<>();
        }
        accessibleCenterIds.add(centerId);
    }
}