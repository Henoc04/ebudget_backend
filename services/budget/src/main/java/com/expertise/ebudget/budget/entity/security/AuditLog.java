package com.expertise.ebudget.budget.entity.security;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Audit log entity for tracking all sensitive operations
 */
@Entity
@Table(name = "audit_log", indexes = {
    @Index(name = "idx_audit_user", columnList = "user_id"),
    @Index(name = "idx_audit_tenant", columnList = "tenant_id"),
    @Index(name = "idx_audit_timestamp", columnList = "timestamp"),
    @Index(name = "idx_audit_resource", columnList = "resource, resource_id"),
    @Index(name = "idx_audit_action", columnList = "action")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * User who performed the action (Keycloak user ID)
     */
    @Column(name = "user_id", nullable = false, length = 100)
    private String userId;

    /**
     * Username for easier querying
     */
    @Column(name = "username", length = 100)
    private String username;

    /**
     * Tenant/Center ID
     */
    @Column(name = "tenant_id")
    private Long tenantId;

    /**
     * Action performed (e.g., CREATE, UPDATE, DELETE, APPROVE, REJECT)
     */
    @Column(name = "action", nullable = false, length = 50)
    private String action;

    /**
     * Resource type (e.g., BUDGET, CENTER, ORDER)
     */
    @Column(name = "resource", nullable = false, length = 50)
    private String resource;

    /**
     * Resource ID if applicable
     */
    @Column(name = "resource_id")
    private Long resourceId;

    /**
     * HTTP method used
     */
    @Column(name = "http_method", length = 10)
    private String httpMethod;

    /**
     * API endpoint called
     */
    @Column(name = "endpoint", length = 255)
    private String endpoint;

    /**
     * IP address of the requester
     */
    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    /**
     * User agent string
     */
    @Column(name = "user_agent", length = 255)
    private String userAgent;

    /**
     * Whether the operation was successful
     */
    @Column(name = "success", nullable = false)
    @Builder.Default
    private Boolean success = true;

    /**
     * Error message if operation failed
     */
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    /**
     * Request payload (JSON)
     */
    @Column(name = "request_payload", columnDefinition = "TEXT")
    private String requestPayload;

    /**
     * Response payload (JSON)
     */
    @Column(name = "response_payload", columnDefinition = "TEXT")
    private String responsePayload;

    /**
     * Additional metadata (JSON)
     */
    @Column(name = "metadata", columnDefinition = "TEXT")
    private String metadata;

    /**
     * Timestamp of the operation
     */
    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    /**
     * Duration of the operation in milliseconds
     */
    @Column(name = "duration_ms")
    private Long durationMs;

    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
    }
}
