package com.expertise.ebudget.common.security.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Base entity for all tenant-aware entities.
 * Automatically manages tenant isolation through the centerId field.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@MappedSuperclass
@EntityListeners(TenantEntityListener.class)
public abstract class TenantAwareEntity {

    /**
     * Tenant/Center ID for multi-tenancy isolation
     */
    @Column(name = "center_id", nullable = false, updatable = false)
    private Long centerId;

    /**
     * Check if entity belongs to the specified tenant
     */
    public boolean belongsToTenant(Long tenantId) {
        return this.centerId != null && this.centerId.equals(tenantId);
    }
}