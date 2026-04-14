package com.expertise.ebudget.common.security.context;

import lombok.extern.slf4j.Slf4j;

/**
 * ThreadLocal holder for security context.
 * Provides request-scoped storage for user authentication and authorization information.
 */
@Slf4j
public class SecurityContextHolder {

    private static final ThreadLocal<SecurityContext> contextHolder = new InheritableThreadLocal<>();

    /**
     * Get the current security context
     *
     * @return SecurityContext or null if not set
     */
    public static SecurityContext getContext() {
        return contextHolder.get();
    }

    /**
     * Set the security context for the current thread
     *
     * @param context SecurityContext to set
     */
    public static void setContext(SecurityContext context) {
        if (context == null) {
            log.warn("Attempting to set null security context");
            return;
        }
        contextHolder.set(context);
        log.debug("Security context set for user: {} (tenant: {})",
            context.getUsername(), context.getTenantId());
    }

    /**
     * Clear the security context for the current thread.
     * Should be called at the end of request processing.
     */
    public static void clear() {
        SecurityContext context = contextHolder.get();
        if (context != null) {
            log.debug("Clearing security context for user: {}", context.getUsername());
        }
        contextHolder.remove();
    }

    /**
     * Get the current user ID
     *
     * @return User ID or null if no context
     */
    public static String getCurrentUserId() {
        SecurityContext context = getContext();
        return context != null ? context.getUserId() : null;
    }

    /**
     * Get the current username
     *
     * @return Username or null if no context
     */
    public static String getCurrentUsername() {
        SecurityContext context = getContext();
        return context != null ? context.getUsername() : null;
    }

    /**
     * Get the current tenant ID
     *
     * @return Tenant ID or null if no context
     */
    public static Long getCurrentTenantId() {
        SecurityContext context = getContext();
        return context != null ? context.getTenantId() : null;
    }

    /**
     * Check if there is an active security context
     *
     * @return true if context exists, false otherwise
     */
    public static boolean hasContext() {
        return contextHolder.get() != null;
    }

    /**
     * Require a security context to be present, throw exception if not
     *
     * @return SecurityContext
     * @throws SecurityException if no context is present
     */
    public static SecurityContext requireContext() {
        SecurityContext context = getContext();
        if (context == null) {
            throw new SecurityException("No security context found. User must be authenticated.");
        }
        return context;
    }

    /**
     * Require a tenant context to be present
     *
     * @return Tenant ID
     * @throws SecurityException if no tenant context
     */
    public static Long requireTenantId() {
        SecurityContext context = requireContext();
        Long tenantId = context.getTenantId();
        if (tenantId == null) {
            throw new SecurityException("No tenant context found. User must be assigned to a center.");
        }
        return tenantId;
    }
}