package com.expertise.ebudget.budget.repository.security;

import com.expertise.ebudget.budget.entity.security.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    /**
     * Find audit logs by user ID
     */
    Page<AuditLog> findByUserId(String userId, Pageable pageable);

    /**
     * Find audit logs by tenant ID
     */
    Page<AuditLog> findByTenantId(Long tenantId, Pageable pageable);

    /**
     * Find audit logs by resource and resource ID
     */
    Page<AuditLog> findByResourceAndResourceId(String resource, Long resourceId, Pageable pageable);

    /**
     * Find audit logs by action
     */
    Page<AuditLog> findByAction(String action, Pageable pageable);

    /**
     * Find audit logs within a time range
     */
    Page<AuditLog> findByTimestampBetween(LocalDateTime start, LocalDateTime end, Pageable pageable);

    /**
     * Find audit logs by user and tenant
     */
    @Query("SELECT a FROM AuditLog a WHERE a.userId = :userId AND a.tenantId = :tenantId ORDER BY a.timestamp DESC")
    Page<AuditLog> findByUserAndTenant(
        @Param("userId") String userId,
        @Param("tenantId") Long tenantId,
        Pageable pageable
    );

    /**
     * Find failed operations
     */
    Page<AuditLog> findBySuccessFalse(Pageable pageable);

    /**
     * Count audit logs by user
     */
    long countByUserId(String userId);

    /**
     * Count audit logs by tenant
     */
    long countByTenantId(Long tenantId);

    /**
     * Find recent audit logs for a resource
     */
    @Query("SELECT a FROM AuditLog a WHERE a.resource = :resource AND a.resourceId = :resourceId " +
           "ORDER BY a.timestamp DESC")
    List<AuditLog> findRecentByResource(
        @Param("resource") String resource,
        @Param("resourceId") Long resourceId,
        Pageable pageable
    );
}
