package com.expertise.ebudget.common.security.filter;

import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import com.expertise.ebudget.common.security.constants.SecurityConstants;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Servlet filter that extracts security context from HTTP headers
 * (injected by the API Gateway) and populates the SecurityContextHolder.
 */
@Slf4j
@Component
@Order(1) // Execute early in the filter chain
public class TenantContextFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        if (!(request instanceof HttpServletRequest httpRequest)) {
            chain.doFilter(request, response);
            return;
        }

        try {
            // Extract security information from headers
            SecurityContext context = extractSecurityContext(httpRequest);

            if (context != null && context.getUserId() != null) {
                SecurityContextHolder.setContext(context);
                log.debug("Security context established for user: {} (tenant: {}, roles: {})",
                    context.getUsername(), context.getTenantId(), context.getRoles());
            } else {
                log.debug("No security context in request headers for: {} {}",
                    httpRequest.getMethod(), httpRequest.getRequestURI());
            }

            // Proceed with the request
            chain.doFilter(request, response);

        } finally {
            // Always clear context after request processing
            SecurityContextHolder.clear();
        }
    }

    /**
     * Extract security context from HTTP headers
     */
    private SecurityContext extractSecurityContext(HttpServletRequest request) {
        String userId = request.getHeader(SecurityConstants.HEADER_USER_ID);
        String username = request.getHeader(SecurityConstants.HEADER_USERNAME);
        String email = request.getHeader(SecurityConstants.HEADER_USER_EMAIL);
        String fullName = request.getHeader(SecurityConstants.HEADER_USER_FULLNAME);
        String tenantIdStr = request.getHeader(SecurityConstants.HEADER_TENANT_ID);
        String rolesStr = request.getHeader(SecurityConstants.HEADER_ROLES);
        String permissionsStr = request.getHeader(SecurityConstants.HEADER_PERMISSIONS);
        String accessibleCentersStr = request.getHeader(SecurityConstants.HEADER_ACCESSIBLE_CENTERS);
        String regionIdStr = request.getHeader(SecurityConstants.HEADER_REGION_ID);

        // If no user ID, no security context
        if (userId == null || userId.isBlank()) {
            return null;
        }

        // Parse tenant ID
        Long tenantId = parseLong(tenantIdStr);

        // Parse region ID
        Long regionId = parseLong(regionIdStr);

        // Parse roles
        Set<String> roles = parseDelimitedString(rolesStr, SecurityConstants.ROLES_DELIMITER);

        // Parse permissions
        Set<String> permissions = parseDelimitedString(permissionsStr, SecurityConstants.PERMISSIONS_DELIMITER);

        // Parse accessible centers
        Set<Long> accessibleCenters = parseDelimitedLongs(accessibleCentersStr, SecurityConstants.CENTERS_DELIMITER);

        // Build security context
        SecurityContext context = SecurityContext.builder()
            .userId(userId)
            .username(username != null ? username : userId)
            .email(email)
            .fullName(fullName)
            .tenantId(tenantId)
            .regionId(regionId)
            .roles(roles)
            .permissions(permissions)
            .accessibleCenterIds(accessibleCenters)
            .build();

        // If tenant ID is set, add it to accessible centers
        if (tenantId != null) {
            context.addAccessibleCenter(tenantId);
        }

        return context;
    }

    /**
     * Parse a Long from string, return null if invalid
     */
    private Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            log.warn("Invalid long value: {}", value);
            return null;
        }
    }

    /**
     * Parse delimited string into Set
     */
    private Set<String> parseDelimitedString(String value, String delimiter) {
        if (value == null || value.isBlank()) {
            return new HashSet<>();
        }
        return Arrays.stream(value.split(delimiter))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.toSet());
    }

    /**
     * Parse delimited string of longs into Set<Long>
     */
    private Set<Long> parseDelimitedLongs(String value, String delimiter) {
        if (value == null || value.isBlank()) {
            return new HashSet<>();
        }
        return Arrays.stream(value.split(delimiter))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .map(s -> {
                try {
                    return Long.parseLong(s);
                } catch (NumberFormatException e) {
                    log.warn("Invalid long in delimited list: {}", s);
                    return null;
                }
            })
            .filter(l -> l != null)
            .collect(Collectors.toSet());
    }

    @Override
    public void init(FilterConfig filterConfig) {
        log.info("TenantContextFilter initialized");
    }

    @Override
    public void destroy() {
        log.info("TenantContextFilter destroyed");
    }
}
