package com.expertise.ebudget.user.controller;

import com.expertise.ebudget.user.dto.NotificationRequest;
import com.expertise.ebudget.user.dto.NotificationResponse;
import com.expertise.ebudget.user.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "User notification API")
public class NotificationController {

    private final NotificationService notificationService;

    // ── Internal endpoint (called by other microservices, no user auth required) ──

    @PostMapping("/api/v1/notifications/internal")
    @Operation(summary = "Create notification (internal service call)")
    public ResponseEntity<NotificationResponse> createInternal(@RequestBody NotificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(notificationService.create(request));
    }

    // ── User-facing endpoints (require authenticated user) ──

    @GetMapping("/api/v1/notifications")
    @Operation(summary = "Get current user notifications")
    public ResponseEntity<List<NotificationResponse>> getMyNotifications(
            @AuthenticationPrincipal UserDetails principal) {
        return ResponseEntity.ok(notificationService.getForUser(principal.getUsername()));
    }

    @GetMapping("/api/v1/notifications/unread-count")
    @Operation(summary = "Get unread notification count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(
            @AuthenticationPrincipal UserDetails principal) {
        long count = notificationService.countUnread(principal.getUsername());
        return ResponseEntity.ok(Map.of("count", count));
    }

    @PatchMapping("/api/v1/notifications/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<Void> markAsRead(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails principal) {
        notificationService.markAsRead(id, principal.getUsername());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/api/v1/notifications/read-all")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<Void> markAllAsRead(
            @AuthenticationPrincipal UserDetails principal) {
        notificationService.markAllAsRead(principal.getUsername());
        return ResponseEntity.noContent().build();
    }
}
