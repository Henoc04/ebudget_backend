package com.expertise.ebudget.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import reactor.core.publisher.Mono;

import java.util.Arrays;

/**
 * CORS Configuration for API Gateway.
 *
 * This configuration handles Cross-Origin Resource Sharing (CORS) for all microservices
 * behind the API Gateway. Individual microservices have CORS disabled as the Gateway
 * acts as the single entry point for all external requests.
 *
 * Key Features:
 * - Supports multiple origin patterns (localhost, 127.0.0.1, production domains)
 * - Allows all standard HTTP methods
 * - Exposes custom headers used by the application (X-Tenant-ID, X-User-ID, etc.)
 * - Supports credentials (cookies, authorization headers)
 * - Caches preflight requests for performance
 *
 * @author eBudget Team
 */
@Configuration
public class CorsConfig {

    @Value("${cors.allowed-origins:http://localhost:*,http://127.0.0.1:*}")
    private String allowedOrigins;

    /**
     * Configures CORS settings for the API Gateway.
     *
     * @return CorsConfigurationSource with comprehensive CORS configuration
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Parse and set allowed origin patterns from configuration
        configuration.setAllowedOriginPatterns(
            Arrays.asList(allowedOrigins.split(","))
        );

        // Allow all standard HTTP methods
        configuration.setAllowedMethods(Arrays.asList(
            "GET",
            "POST",
            "PUT",
            "PATCH",
            "DELETE",
            "OPTIONS",
            "HEAD"
        ));

        // Restrict to known headers only — wildcard "*" defeats CORS protections
        configuration.setAllowedHeaders(Arrays.asList(
            // Auth
            "Authorization",
            // Content negotiation
            "Content-Type",
            "Accept",
            "Origin",
            "X-Requested-With",
            // Cache-control headers (sent automatically by browsers)
            "Cache-Control",
            "Pragma",
            "Expires",
            // Conditional request headers (sent automatically by browsers)
            "If-Modified-Since",
            "If-None-Match",
            "If-Match",
            "If-Unmodified-Since",
            // Application-level cache control
            "X-No-Cache"
        ));

        // Expose custom application headers to the client
        configuration.setExposedHeaders(Arrays.asList(
            // Authentication
            "Authorization",

            // Content headers
            "Content-Disposition",
            "Content-Type",

            // Multi-tenancy and user context headers
            "X-Tenant-ID",
            "X-User-ID",
            "X-User-Email",
            "X-User-Roles",

            // Pagination headers
            "X-Total-Count",
            "X-Page-Number",
            "X-Page-Size",

            // CORS headers
            "Access-Control-Allow-Origin",
            "Access-Control-Allow-Credentials"
        ));

        // Allow credentials (cookies, authorization headers, TLS client certificates)
        configuration.setAllowCredentials(true);

        // Cache preflight response for 1 hour to reduce OPTIONS requests
        configuration.setMaxAge(3600L);

        // Apply this configuration to all routes
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    /**
     * KeyResolver that identifies rate-limit clients by their IP address.
     * Falls back to "unknown" when no remote address is available.
     *
     * @return KeyResolver based on client IP
     */
    @Bean
    public KeyResolver ipKeyResolver() {
        return exchange -> Mono.just(
            exchange.getRequest().getRemoteAddress() != null
                ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                : "unknown"
        );
    }
}
