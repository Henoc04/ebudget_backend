package com.expertise.ebudget.common.security.exception;

/**
 * Exception thrown when a user attempts to access a resource
 * belonging to a tenant they don't have access to.
 */
public class TenantAccessDeniedException extends SecurityException {

    public TenantAccessDeniedException(String message) {
        super(message);
    }

    public TenantAccessDeniedException(String message, Throwable cause) {
        super(message, cause);
    }

    public static TenantAccessDeniedException forCenter(Long centerId, String username) {
        return new TenantAccessDeniedException(
            String.format("User '%s' does not have access to center %d", username, centerId)
        );
    }

    public static TenantAccessDeniedException forResource(String resourceType, Long resourceId, String username) {
        return new TenantAccessDeniedException(
            String.format("User '%s' does not have access to %s with ID %d", username, resourceType, resourceId)
        );
    }
}
