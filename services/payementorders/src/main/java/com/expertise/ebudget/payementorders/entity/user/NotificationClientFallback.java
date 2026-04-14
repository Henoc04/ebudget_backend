package com.expertise.ebudget.payementorders.entity.user;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NotificationClientFallback implements NotificationClient {

    @Override
    public void createNotification(NotificationRequest request) {
        log.warn("Fallback: Unable to send notification to {} - user-service unavailable", request.getRecipientUsername());
    }
}
