package com.expertise.ebudget.budget.security;

import com.expertise.ebudget.budget.entity.user.UserClient;
import com.expertise.ebudget.common.security.client.UserSyncRequest;
import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.HashSet;

/**
 * Filter that synchronizes users to the user-service.
 *
 * This filter runs AFTER TenantContextFilter (Order 1) to ensure
 * the security context is already populated when this filter executes.
 *
 * On each authenticated request, it calls the user-service to sync the user.
 */
@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class UserSyncFilter implements Filter {

    private final UserClient userClient;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        if (!(request instanceof HttpServletRequest)) {
            chain.doFilter(request, response);
            return;
        }

        try {
            SecurityContext context = SecurityContextHolder.getContext();

            if (context != null && context.getUserId() != null) {
                syncUserIfNeeded(context);
            }
        } catch (Exception e) {
            log.warn("Failed to sync user: {}", e.getMessage());
        }

        chain.doFilter(request, response);
    }

    private void syncUserIfNeeded(SecurityContext context) {
        try {
            Long userId = null;
            try {
                userId = Long.parseLong(context.getUserId());
            } catch (NumberFormatException e) {
                log.debug("User ID is not numeric: {}", context.getUserId());
            }

            UserSyncRequest request = UserSyncRequest.builder()
                    .userId(userId)
                    .username(context.getUsername())
                    .email(context.getEmail())
                    .tenantId(context.getTenantId())
                    .roles(context.getRoles() != null ? context.getRoles() : new HashSet<>())
                    .accessibleCenterIds(context.getAccessibleCenterIds())
                    .build();

            userClient.syncUser(request);
        } catch (Exception e) {
            log.error("Error syncing user {}: {}", context.getUserId(), e.getMessage());
        }
    }

    @Override
    public void init(FilterConfig filterConfig) {
        log.info("UserSyncFilter initialized - users will be synchronized via user-service");
    }

    @Override
    public void destroy() {
        log.info("UserSyncFilter destroyed");
    }
}
