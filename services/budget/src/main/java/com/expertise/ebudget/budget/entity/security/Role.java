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
 * Role entity that defines application roles and their permissions
 */
@Entity
@Table(name = "app_role")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Role name (e.g., ADMIN, MANAGER, ACCOUNTANT, VIEWER)
     */
    @Column(name = "name", nullable = false, unique = true, length = 50)
    private String name;

    /**
     * Role description
     */
    @Column(name = "description", length = 255)
    private String description;

    /**
     * Permissions associated with this role
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "role_permissions",
        joinColumns = @JoinColumn(name = "role_id"),
        inverseJoinColumns = @JoinColumn(name = "permission_id")
    )
    @org.hibernate.annotations.BatchSize(size = 30)
    @Builder.Default
    private Set<Permission> permissions = new HashSet<>();

    /**
     * Creation timestamp
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    /**
     * Add a permission to this role
     */
    public void addPermission(Permission permission) {
        if (permissions == null) {
            permissions = new HashSet<>();
        }
        permissions.add(permission);
    }

    /**
     * Remove a permission from this role
     */
    public void removePermission(Permission permission) {
        if (permissions != null) {
            permissions.remove(permission);
        }
    }

    /**
     * Check if role has a specific permission
     */
    public boolean hasPermission(String permissionName) {
        return permissions != null && permissions.stream()
            .anyMatch(p -> p.getName().equals(permissionName));
    }
}
