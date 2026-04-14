package com.expertise.ebudget.budget.entity.user;

import com.expertise.ebudget.common.security.client.UserResponse;
import com.expertise.ebudget.common.security.client.UserSyncRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "user-service", url = "${user-service.url:}", fallback = UserClientFallback.class)
public interface UserClient {

    @PostMapping("/api/v1/users/sync")
    UserResponse syncUser(@RequestBody UserSyncRequest request);

    @GetMapping("/api/v1/users/{id}")
    UserResponse getUserById(@PathVariable("id") Long id);

    @GetMapping("/api/v1/users/username/{username}")
    UserResponse getUserByUsername(@PathVariable("username") String username);

    @GetMapping("/api/v1/users/center/{centerId}")
    List<UserResponse> getUsersByCenter(@PathVariable("centerId") Long centerId);

    @GetMapping("/api/v1/users/role/{roleName}")
    List<UserResponse> getUsersByRole(@PathVariable("roleName") String roleName);
}
