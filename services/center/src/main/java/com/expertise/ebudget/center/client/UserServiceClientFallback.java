package com.expertise.ebudget.center.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class UserServiceClientFallback implements UserServiceClient {

    @Override
    public void assignRegion(Long userId, Long regionId) {
        log.warn("user-service unavailable — could not assign region {} to user {}", regionId, userId);
    }

    @Override
    public void unassignRegion(Long userId) {
        log.warn("user-service unavailable — could not unassign region from user {}", userId);
    }
}
