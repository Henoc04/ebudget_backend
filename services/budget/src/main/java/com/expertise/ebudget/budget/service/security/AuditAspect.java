package com.expertise.ebudget.budget.service.security;

import com.expertise.ebudget.budget.entity.security.AuditLog;
import com.expertise.ebudget.budget.repository.security.AuditLogRepository;
import com.expertise.ebudget.common.security.annotation.Auditable;
import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.time.LocalDateTime;

/**
 * Aspect for automatic audit logging of methods annotated with @Auditable.
 * Captures method execution details including request/response payloads,
 * user context, and execution success/failure.
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    /**
     * Around advice for methods annotated with @Auditable
     */
    @Around("@annotation(com.expertise.ebudget.common.security.annotation.Auditable)")
    public Object auditMethod(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        // Get method and annotation
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        Auditable auditable = method.getAnnotation(Auditable.class);

        // Get security context
        SecurityContext context = SecurityContextHolder.getContext();

        // Get HTTP request details
        HttpServletRequest request = getCurrentHttpRequest();

        // Build audit log
        AuditLog auditLog = AuditLog.builder()
                .timestamp(LocalDateTime.now())
                .action(auditable.action())
                .resource(auditable.resource())
                .build();

        // Populate user information
        if (context != null) {
            auditLog.setUserId(context.getUserId());
            auditLog.setUsername(context.getUsername());
            auditLog.setTenantId(context.getTenantId());
        } else {
            auditLog.setUserId("anonymous");
            auditLog.setUsername("anonymous");
        }

        // Populate HTTP request information
        if (request != null) {
            auditLog.setHttpMethod(request.getMethod());
            auditLog.setEndpoint(request.getRequestURI());
            auditLog.setIpAddress(getClientIpAddress(request));
            auditLog.setUserAgent(request.getHeader("User-Agent"));
        }

        // Capture request payload if enabled
        if (auditable.logRequest() && joinPoint.getArgs().length > 0) {
            try {
                String requestPayload = objectMapper.writeValueAsString(joinPoint.getArgs());
                // Limit payload size to avoid huge logs
                if (requestPayload.length() > 5000) {
                    requestPayload = requestPayload.substring(0, 5000) + "... [truncated]";
                }
                auditLog.setRequestPayload(requestPayload);
            } catch (JsonProcessingException e) {
                log.warn("Failed to serialize request payload for audit log", e);
                auditLog.setRequestPayload("[Serialization failed]");
            }
        }

        Object result = null;
        try {
            // Execute the method
            result = joinPoint.proceed();

            // Mark as successful
            auditLog.setSuccess(true);

            // Capture response payload if enabled
            if (auditable.logResponse() && result != null) {
                try {
                    String responsePayload = objectMapper.writeValueAsString(result);
                    // Limit payload size
                    if (responsePayload.length() > 5000) {
                        responsePayload = responsePayload.substring(0, 5000) + "... [truncated]";
                    }
                    auditLog.setResponsePayload(responsePayload);
                } catch (JsonProcessingException e) {
                    log.warn("Failed to serialize response payload for audit log", e);
                    auditLog.setResponsePayload("[Serialization failed]");
                }
            }

            return result;

        } catch (Exception e) {
            // Mark as failed and capture error
            auditLog.setSuccess(false);
            auditLog.setErrorMessage(e.getMessage());

            // Re-throw the exception
            throw e;

        } finally {
            // Calculate duration
            long duration = System.currentTimeMillis() - startTime;
            auditLog.setDurationMs(duration);

            // Save audit log asynchronously (don't block the main flow)
            try {
                auditLogRepository.save(auditLog);
                log.debug("Audit log saved: {} {} by user {} ({}ms)",
                        auditable.action(), auditable.resource(),
                        auditLog.getUsername(), duration);
            } catch (Exception e) {
                log.error("Failed to save audit log", e);
                // Don't fail the main operation if audit logging fails
            }
        }
    }

    /**
     * Get the current HTTP request from thread-local
     */
    private HttpServletRequest getCurrentHttpRequest() {
        try {
            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attributes != null ? attributes.getRequest() : null;
        } catch (Exception e) {
            log.warn("Failed to get current HTTP request", e);
            return null;
        }
    }

    /**
     * Extract client IP address from request, considering proxy headers
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String[] headerNames = {
                "X-Forwarded-For",
                "X-Real-IP",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP",
                "HTTP_X_FORWARDED_FOR",
                "HTTP_X_FORWARDED",
                "HTTP_X_CLUSTER_CLIENT_IP",
                "HTTP_CLIENT_IP",
                "HTTP_FORWARDED_FOR",
                "HTTP_FORWARDED",
                "HTTP_VIA",
                "REMOTE_ADDR"
        };

        for (String header : headerNames) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // X-Forwarded-For may contain multiple IPs, take the first one
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        }

        return request.getRemoteAddr();
    }
}
