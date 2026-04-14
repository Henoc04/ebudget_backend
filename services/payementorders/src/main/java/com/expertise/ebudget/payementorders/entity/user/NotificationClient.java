package com.expertise.ebudget.payementorders.entity.user;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
    name = "user-service",
    contextId = "notificationClient-paymentorders",
    url = "${user-service.url:}",
    fallback = NotificationClientFallback.class
)
public interface NotificationClient {

    @PostMapping("/api/v1/notifications/internal")
    void createNotification(@RequestBody NotificationRequest request);
}
