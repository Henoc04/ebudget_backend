package com.expertise.ebudget.gateway.security;

import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Predicate;

@Component
public class RouteValidator {

    private static final List<String> OPEN_API_ENDPOINTS = List.of(
            // Auth endpoints
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/reset-password",

            // Actuator health only (metrics/info require auth)
            "/actuator/health",

            // Swagger/OpenAPI
            "/swagger-ui",
            "/v3/api-docs",
            "/swagger-resources"
            // Note: /eureka endpoints removed — Eureka registry must not be publicly accessible
    );

    public Predicate<ServerHttpRequest> isSecured =
            request -> OPEN_API_ENDPOINTS.stream()
                    .noneMatch(uri -> request.getURI().getPath().startsWith(uri));

    public boolean isOpenEndpoint(ServerHttpRequest request) {
        String path = request.getURI().getPath();

        // Check exact matches and prefixes
        return OPEN_API_ENDPOINTS.stream()
                .anyMatch(path::startsWith);
    }
}
