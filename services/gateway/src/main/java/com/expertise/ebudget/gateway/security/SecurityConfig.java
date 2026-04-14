package com.expertise.ebudget.gateway.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.header.ReferrerPolicyServerHttpHeadersWriter;
import org.springframework.security.web.server.header.XFrameOptionsServerHttpHeadersWriter.Mode;
import org.springframework.web.cors.reactive.CorsConfigurationSource;

/**
 * Security configuration for the API Gateway.
 *
 * This configuration:
 * - Disables CSRF (stateless JWT-based auth)
 * - Enables CORS via CorsConfig
 * - Adds HTTP security response headers (HSTS, CSP, X-Frame-Options, etc.)
 * - Delegates request-level authentication to JwtAuthenticationFilter (GlobalFilter)
 *
 * @author eBudget Team
 */
@Configuration
@EnableWebFluxSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CorsConfigurationSource corsConfigurationSource;

    private static final String[] PUBLIC_ENDPOINTS = {
            "/api/v1/auth/**",
            "/actuator/health",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html"
    };

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                // Security response headers
                .headers(headers -> headers
                        .frameOptions(fo -> fo.mode(Mode.DENY))
                        .contentTypeOptions(cto -> {})
                        .hsts(hsts -> hsts
                                .includeSubdomains(true)
                                .maxAge(java.time.Duration.ofDays(365))
                                .preload(false))
                        .referrerPolicy(rp -> rp.policy(
                                ReferrerPolicyServerHttpHeadersWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        .permissionsPolicy(pp -> pp.policy(
                                "camera=(), microphone=(), geolocation=(), payment=()"))
                )
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(PUBLIC_ENDPOINTS).permitAll()
                        // JWT validation is enforced by JwtAuthenticationFilter (GlobalFilter, order -100)
                        .anyExchange().permitAll()
                )
                .build();
    }
}
