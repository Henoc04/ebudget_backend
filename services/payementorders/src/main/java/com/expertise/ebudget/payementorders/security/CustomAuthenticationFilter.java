package com.expertise.ebudget.payementorders.security;

import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.stream.Collectors;

/**
 * Filter that bridges custom SecurityContext to Spring Security's Authentication.
 *
 * This filter reads from the custom SecurityContextHolder (populated by TenantContextFilter)
 * and creates a Spring Security Authentication object so that @PreAuthorize annotations work correctly.
 */
@Slf4j
@Component
public class CustomAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // Get custom security context
        SecurityContext customContext = SecurityContextHolder.getContext();

        if (customContext != null && customContext.getUserId() != null) {
            // Convert roles to Spring Security authorities
            var authorities = customContext.getRoles().stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .collect(Collectors.toList());

            // Add permissions as authorities
            customContext.getPermissions().forEach(permission ->
                    authorities.add(new SimpleGrantedAuthority(permission))
            );

            // Create Spring Security authentication
            var authentication = new UsernamePasswordAuthenticationToken(
                    customContext.getUsername(),
                    null, // no credentials
                    authorities
            );

            // Set to Spring Security's context
            org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(authentication);

            log.debug("Bridged custom context to Spring Security for user: {} with authorities: {}",
                     customContext.getUsername(), authorities);
        }

        filterChain.doFilter(request, response);
    }
}
