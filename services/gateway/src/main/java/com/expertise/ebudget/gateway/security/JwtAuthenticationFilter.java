package com.expertise.ebudget.gateway.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private final JwtService jwtService;
    private final RouteValidator routeValidator;

    /** Internal headers injected by the gateway — must be stripped from any incoming client request. */
    private static final List<String> INTERNAL_HEADERS = List.of(
            "X-User-Id", "X-Username", "X-User-Email", "X-User-FullName",
            "X-Roles", "X-Permissions", "X-Tenant-Id", "X-Accessible-Centers", "X-Region-Id"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        // Always strip internal headers from client requests to prevent header injection
        ServerHttpRequest sanitized = request.mutate()
                .headers(h -> INTERNAL_HEADERS.forEach(h::remove))
                .build();
        exchange = exchange.mutate().request(sanitized).build();

        // Skip authentication for open endpoints
        if (routeValidator.isOpenEndpoint(sanitized)) {
            return chain.filter(exchange);
        }

        // Check for Authorization header
        if (!sanitized.getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
            return onError(exchange, "Missing Authorization header", HttpStatus.UNAUTHORIZED);
        }

        String authHeader = sanitized.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return onError(exchange, "Invalid Authorization header format", HttpStatus.UNAUTHORIZED);
        }

        String token = authHeader.substring(7);

        // Validate token
        if (!jwtService.isTokenValid(token)) {
            return onError(exchange, "Invalid or expired token", HttpStatus.UNAUTHORIZED);
        }

        // Extract user info from token and add to headers for downstream services
        try {
            ServerHttpRequest mutatedRequest = addUserInfoToHeaders(sanitized, token);
            return chain.filter(exchange.mutate().request(mutatedRequest).build());
        } catch (Exception e) {
            log.error("Error processing JWT token: {}", e.getMessage());
            return onError(exchange, "Error processing token", HttpStatus.UNAUTHORIZED);
        }
    }

    private ServerHttpRequest addUserInfoToHeaders(ServerHttpRequest request, String token) {
        Long userId = jwtService.extractUserId(token);
        String username = jwtService.extractUsername(token);
        String email = jwtService.extractEmail(token);
        String fullName = jwtService.extractFullName(token);
        Set<String> roles = jwtService.extractRoles(token);
        Set<String> permissions = jwtService.extractPermissions(token);
        Long primaryCenterId = jwtService.extractPrimaryCenterId(token);
        Set<Long> assignedCenterIds = jwtService.extractAssignedCenterIds(token);

        ServerHttpRequest.Builder builder = request.mutate()
                .header("X-User-Id", userId != null ? userId.toString() : "")
                .header("X-Username", username != null ? username : "")
                .header("X-User-Email", email != null ? email : "")
                .header("X-User-FullName", fullName != null ? fullName : "")
                .header("X-Roles", String.join(",", roles))
                .header("X-Permissions", String.join(",", permissions));

        if (primaryCenterId != null) {
            builder.header("X-Tenant-Id", primaryCenterId.toString());
        }

        if (assignedCenterIds != null && !assignedCenterIds.isEmpty()) {
            String centersStr = assignedCenterIds.stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));
            builder.header("X-Accessible-Centers", centersStr);
        }

        Long regionId = jwtService.extractRegionId(token);
        if (regionId != null) {
            builder.header("X-Region-Id", regionId.toString());
        }

        log.debug("User {} authenticated, forwarding request to: {}", username, request.getPath());

        return builder.build();
    }

    private Mono<Void> onError(ServerWebExchange exchange, String message, HttpStatus status) {
        log.warn("Authentication failed: {} - Path: {}", message, exchange.getRequest().getPath());
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().add("Content-Type", "application/json");
        String body = String.format("{\"error\":\"%s\",\"message\":\"%s\"}", status.getReasonPhrase(), message);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body.getBytes())));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
