package com.expertise.ebudget.common.security.constants;

/**
 * Constants used throughout the security system.
 * These constants are shared across all microservices.
 */
public final class SecurityConstants {

    private SecurityConstants() {
        throw new UnsupportedOperationException("Utility class");
    }

    // ============================================
    // HTTP Headers (injected by Gateway)
    // ============================================
    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USERNAME = "X-Username";
    public static final String HEADER_USER_EMAIL = "X-User-Email";
    public static final String HEADER_USER_FULLNAME = "X-User-FullName";
    public static final String HEADER_TENANT_ID = "X-Tenant-Id";
    public static final String HEADER_ROLES = "X-Roles";
    public static final String HEADER_PERMISSIONS = "X-Permissions";
    public static final String HEADER_ACCESSIBLE_CENTERS = "X-Accessible-Centers";
    public static final String HEADER_REGION_ID = "X-Region-Id";
    public static final String HEADER_AUTHORIZATION = "Authorization";

    // ============================================
    // JWT Claims (our custom JWT structure)
    // ============================================
    public static final String CLAIM_USER_ID = "userId";
    public static final String CLAIM_USERNAME = "sub";
    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_FULLNAME = "fullName";
    public static final String CLAIM_ROLES = "roles";
    public static final String CLAIM_PERMISSIONS = "permissions";
    public static final String CLAIM_PRIMARY_CENTER_ID = "primaryCenterId";
    public static final String CLAIM_ACCESSIBLE_CENTERS = "assignedCenterIds";
    public static final String CLAIM_REGION_ID = "regionId";

    // ============================================
    // Roles
    // ============================================
    public static final String ROLE_PREFIX = "ROLE_";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_MANAGER = "MANAGER";
    public static final String ROLE_ACCOUNTANT = "ACCOUNTANT";
    public static final String ROLE_VIEWER = "VIEWER";

    // ============================================
    // Permissions - Budget
    // ============================================
    public static final String PERMISSION_BUDGET_CREATE = "BUDGET_CREATE";
    public static final String PERMISSION_BUDGET_READ = "BUDGET_READ";
    public static final String PERMISSION_BUDGET_UPDATE = "BUDGET_UPDATE";
    public static final String PERMISSION_BUDGET_DELETE = "BUDGET_DELETE";
    public static final String PERMISSION_BUDGET_APPROVE = "BUDGET_APPROVE";
    public static final String PERMISSION_BUDGET_REJECT = "BUDGET_REJECT";

    // ============================================
    // Permissions - Center
    // ============================================
    public static final String PERMISSION_CENTER_CREATE = "CENTER_CREATE";
    public static final String PERMISSION_CENTER_READ = "CENTER_READ";
    public static final String PERMISSION_CENTER_UPDATE = "CENTER_UPDATE";
    public static final String PERMISSION_CENTER_DELETE = "CENTER_DELETE";

    // ============================================
    // Permissions - Order
    // ============================================
    public static final String PERMISSION_ORDER_CREATE = "ORDER_CREATE";
    public static final String PERMISSION_ORDER_READ = "ORDER_READ";
    public static final String PERMISSION_ORDER_UPDATE = "ORDER_UPDATE";
    public static final String PERMISSION_ORDER_DELETE = "ORDER_DELETE";
    public static final String PERMISSION_ORDER_APPROVE = "ORDER_APPROVE";

    // ============================================
    // Permissions - User Management
    // ============================================
    public static final String PERMISSION_USER_CREATE = "USER_CREATE";
    public static final String PERMISSION_USER_READ = "USER_READ";
    public static final String PERMISSION_USER_UPDATE = "USER_UPDATE";
    public static final String PERMISSION_USER_DELETE = "USER_DELETE";
    public static final String PERMISSION_ROLE_MANAGE = "ROLE_MANAGE";

    // ============================================
    // Default Values
    // ============================================
    public static final String DEFAULT_SYSTEM_USER = "system";
    public static final String ROLES_DELIMITER = ",";
    public static final String CENTERS_DELIMITER = ",";
    public static final String PERMISSIONS_DELIMITER = ",";
}
