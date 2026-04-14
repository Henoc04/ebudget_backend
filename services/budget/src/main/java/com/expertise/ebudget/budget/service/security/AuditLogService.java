package com.expertise.ebudget.budget.service.security;

import com.expertise.ebudget.budget.entity.security.AuditLog;
import com.expertise.ebudget.budget.repository.security.AuditLogRepository;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for querying and managing audit logs
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Get audit logs for a specific user
     */
    public Page<AuditLog> getAuditLogsByUser(String userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        return auditLogRepository.findByUserId(userId, pageable);
    }

    /**
     * Get audit logs for current user
     */
    public Page<AuditLog> getCurrentUserAuditLogs(int page, int size) {
        String userId = SecurityContextHolder.getCurrentUserId();
        if (userId == null) {
            throw new SecurityException("No user context found");
        }
        return getAuditLogsByUser(userId, page, size);
    }

    /**
     * Get audit logs for a specific tenant
     */
    public Page<AuditLog> getAuditLogsByTenant(Long tenantId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        return auditLogRepository.findByTenantId(tenantId, pageable);
    }

    /**
     * Get audit logs for current tenant
     */
    public Page<AuditLog> getCurrentTenantAuditLogs(int page, int size) {
        Long tenantId = SecurityContextHolder.getCurrentTenantId();
        if (tenantId == null) {
            throw new SecurityException("No tenant context found");
        }
        return getAuditLogsByTenant(tenantId, page, size);
    }

    /**
     * Get audit logs for a specific resource
     */
    public Page<AuditLog> getAuditLogsByResource(String resource, Long resourceId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        return auditLogRepository.findByResourceAndResourceId(resource, resourceId, pageable);
    }

    /**
     * Get recent audit logs for a resource (last 10)
     */
    public List<AuditLog> getRecentAuditLogsForResource(String resource, Long resourceId) {
        Pageable pageable = PageRequest.of(0, 10);
        return auditLogRepository.findRecentByResource(resource, resourceId, pageable);
    }

    /**
     * Get audit logs by action
     */
    public Page<AuditLog> getAuditLogsByAction(String action, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        return auditLogRepository.findByAction(action, pageable);
    }

    /**
     * Get audit logs within a time range
     */
    public Page<AuditLog> getAuditLogsByTimeRange(LocalDateTime start, LocalDateTime end, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        return auditLogRepository.findByTimestampBetween(start, end, pageable);
    }

    /**
     * Get failed operations
     */
    public Page<AuditLog> getFailedOperations(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        return auditLogRepository.findBySuccessFalse(pageable);
    }

    /**
     * Get audit statistics for a user
     */
    public long getUserAuditCount(String userId) {
        return auditLogRepository.countByUserId(userId);
    }

    /**
     * Get audit statistics for a tenant
     */
    public long getTenantAuditCount(Long tenantId) {
        return auditLogRepository.countByTenantId(tenantId);
    }
}
