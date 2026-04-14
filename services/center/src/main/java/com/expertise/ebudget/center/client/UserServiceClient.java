package com.expertise.ebudget.center.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", fallback = UserServiceClientFallback.class)
public interface UserServiceClient {

    @PatchMapping("/api/v1/users/{userId}/region/{regionId}")
    void assignRegion(@PathVariable("userId") Long userId, @PathVariable("regionId") Long regionId);

    @DeleteMapping("/api/v1/users/{userId}/region")
    void unassignRegion(@PathVariable("userId") Long userId);
}
