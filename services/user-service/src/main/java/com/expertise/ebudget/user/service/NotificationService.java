package com.expertise.ebudget.user.service;

import com.expertise.ebudget.user.dto.NotificationRequest;
import com.expertise.ebudget.user.dto.NotificationResponse;
import com.expertise.ebudget.user.entity.AppNotification;
import com.expertise.ebudget.user.repository.AppNotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final AppNotificationRepository repository;

    @Transactional
    public NotificationResponse create(NotificationRequest request) {
        AppNotification notification = AppNotification.builder()
                .recipientUsername(request.getRecipientUsername())
                .title(request.getTitle())
                .message(request.getMessage())
                .type(request.getType() != null ? request.getType() : "INFO")
                .category(request.getCategory() != null ? request.getCategory() : "SYSTEM")
                .link(request.getLink())
                .build();
        return toResponse(repository.save(notification));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getForUser(String username) {
        return repository.findTop50ByRecipientUsername(username)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long countUnread(String username) {
        return repository.countByRecipientUsernameAndReadFalse(username);
    }

    @Transactional
    public void markAsRead(Long id, String username) {
        int updated = repository.markAsRead(id, username);
        if (updated == 0) {
            log.warn("Notification {} not found for user {}", id, username);
        }
    }

    @Transactional
    public void markAllAsRead(String username) {
        repository.markAllAsRead(username);
    }

    private NotificationResponse toResponse(AppNotification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .recipientUsername(n.getRecipientUsername())
                .title(n.getTitle())
                .message(n.getMessage())
                .type(n.getType())
                .category(n.getCategory())
                .link(n.getLink())
                .read(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
