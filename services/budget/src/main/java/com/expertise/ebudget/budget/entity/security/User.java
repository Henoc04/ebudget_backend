package com.expertise.ebudget.budget.entity.security;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * User entity that mirrors Keycloak users and stores application-specific data.
 * The user ID matches the Keycloak subject (sub) claim.
 */
@Entity
@Table(name = "app_user", indexes = {
    @Index(name = "idx_user_username", columnList = "username"),
    @Index(name = "idx_user_email", columnList = "email")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

    /**
     * Keycloak user ID (sub claim from JWT)
     */
    @Id
    @Column(name = "id", length = 100)
    private String id;

    /**
     * Username (preferred_username from Keycloak)
     */
    @Column(name = "username", nullable = false, unique = true, length = 100)
    private String username;

    /**
     * Email address
     */
    @Column(name = "email", length = 150)
    private String email;

    /**
     * First name
     */
    @Column(name = "first_name", length = 100)
    private String firstName;

    /**
     * Last name
     */
    @Column(name = "last_name", length = 100)
    private String lastName;

    /**
     * Whether the user is active
     */
    @Column(name = "active", nullable = false)
    @Builder.Default
    private Boolean active = true;

    /**
     * Primary center/tenant ID for this user
     */
    @Column(name = "primary_center_id")
    private Long primaryCenterId;

    /**
     * Centers this user has access to
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_centers", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "center_id")
    @Builder.Default
    private Set<Long> assignedCenterIds = new HashSet<>();

    /**
     * Roles assigned to this user (synced from Keycloak)
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role_name", length = 50)
    @Builder.Default
    private Set<String> roles = new HashSet<>();

    /**
     * Last login timestamp
     */
    @Column(name = "last_login")
    private LocalDateTime lastLogin;

    /**
     * Account creation timestamp
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Last update timestamp
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Check if user has a specific role
     */
    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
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
        return assignedCenterIds != null && assignedCenterIds.contains(centerId);
    }

    /**
     * Add a center to user's accessible centers
     */
    public void addCenter(Long centerId) {
        if (assignedCenterIds == null) {
            assignedCenterIds = new HashSet<>();
        }
        assignedCenterIds.add(centerId);
    }

    /**
     * Remove a center from user's accessible centers
     */
    public void removeCenter(Long centerId) {
        if (assignedCenterIds != null) {
            assignedCenterIds.remove(centerId);
        }
    }
}
