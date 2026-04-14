package com.expertise.ebudget.common.security.entity;

import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import lombok.extern.slf4j.Slf4j;

/**
 * JPA entity listener that automatically injects the current tenant ID
 * into tenant-aware entities before persist and update operations.
 */
@Slf4j
public class TenantEntityListener {

    /**
     * Automatically set tenant ID before persisting new entity
     */
    @PrePersist
    public void setTenantOnPersist(Object entity) {
        if (entity instanceof TenantAwareEntity tenantEntity) {
            // Only set if not already set
            if (tenantEntity.getCenterId() == null) {
                Long tenantId = SecurityContextHolder.getCurrentTenantId();
                if (tenantId != null) {
                    tenantEntity.setCenterId(tenantId);
                    log.debug("Auto-assigned tenant {} to entity {}", tenantId, entity.getClass().getSimpleName());
                } else {
                    log.warn("No tenant context found when persisting entity: {}", entity.getClass().getSimpleName());
                }
            }
        }
    }

    /**
     * Validate tenant ID hasn't changed on update
     */
    @PreUpdate
    public void validateTenantOnUpdate(Object entity) {
        if (entity instanceof TenantAwareEntity tenantEntity) {
            Long currentTenantId = SecurityContextHolder.getCurrentTenantId();
            Long entityTenantId = tenantEntity.getCenterId();

            if (entityTenantId == null) {
                log.error("Tenant ID is null on entity update: {}", entity.getClass().getSimpleName());
                throw new SecurityException("Tenant ID cannot be null");
            }

            // For non-admin users, verify tenant matches
            if (currentTenantId != null && !entityTenantId.equals(currentTenantId)) {
                // Multi-center users (e.g. REGISSEUR) have a primary tenant but can access
                // multiple centers — allow update if entity's center is in their accessible set.
                var context = SecurityContextHolder.getContext();
                if (context != null) {
                    var accessible = context.getAccessibleCenterIds();
                    if (accessible != null && accessible.contains(entityTenantId)) {
                        return;
                    }
                }
                log.error("Tenant mismatch on update. Entity tenant: {}, Current tenant: {}",
                    entityTenantId, currentTenantId);
                throw new SecurityException("Cannot modify entity from different tenant");
            }
        }
    }
}
