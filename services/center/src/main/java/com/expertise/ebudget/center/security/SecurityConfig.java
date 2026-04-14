package com.expertise.ebudget.center.security;

import com.expertise.ebudget.common.security.filter.TenantContextFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Security configuration for Center Service.
 *
 * This service relies on the API Gateway for JWT validation.
 * The TenantContextFilter extracts security information from headers
 * injected by the Gateway.
 * The CustomAuthenticationFilter bridges the custom context to Spring Security.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final TenantContextFilter tenantContextFilter;
    private final CustomAuthenticationFilter customAuthenticationFilter;

    public SecurityConfig(TenantContextFilter tenantContextFilter,
                         CustomAuthenticationFilter customAuthenticationFilter) {
        this.tenantContextFilter = tenantContextFilter;
        this.customAuthenticationFilter = customAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                // CORS is disabled - handled by API Gateway
                .cors(cors -> cors.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Public endpoints
                        .requestMatchers("/actuator/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-resources/**").permitAll()
                        // All other endpoints require authentication
                        .anyRequest().authenticated()
                )
                // Add TenantContextFilter to extract security context from headers
                .addFilterBefore(tenantContextFilter, UsernamePasswordAuthenticationFilter.class)
                // Add CustomAuthenticationFilter to bridge custom context to Spring Security
                .addFilterAfter(customAuthenticationFilter, TenantContextFilter.class);

        return http.build();
    }
}
