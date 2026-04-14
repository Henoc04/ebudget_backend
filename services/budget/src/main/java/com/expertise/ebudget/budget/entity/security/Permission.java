package com.expertise.ebudget.budget.entity.security;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Permission entity that defines fine-grained access control
 */
@Entity
@Table(name = "app_permission", indexes = {
    @Index(name = "idx_permission_name", columnList = "name"),
    @Index(name = "idx_permission_resource_action", columnList = "resource, action")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Permission name (e.g., BUDGET_CREATE, BUDGET_READ, BUDGET_APPROVE)
     */
    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    /**
     * Resource this permission applies to (e.g., BUDGET, CENTER, ORDER)
     */
    @Column(name = "resource", nullable = false, length = 50)
    private String resource;

    /**
     * Action this permission allows (e.g., CREATE, READ, UPDATE, DELETE, APPROVE)
     */
    @Column(name = "action", nullable = false, length = 50)
    private String action;

    /**
     * Description of this permission
     */
    @Column(name = "description", length = 255)
    private String description;

    /**
     * Creation timestamp
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
