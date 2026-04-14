package com.expertise.ebudget.budget.entity.user;

import com.expertise.ebudget.common.security.client.UserResponse;
import com.expertise.ebudget.common.security.client.UserSyncRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Slf4j
@Component
public class UserClientFallback implements UserClient {

    @Override
    public UserResponse syncUser(UserSyncRequest request) {
        log.warn("Fallback: Unable to sync user {} - user-service unavailable", request.getUsername());
        return null;
    }

    @Override
    public UserResponse getUserById(Long id) {
        log.warn("Fallback: Unable to get user by id {} - user-service unavailable", id);
        return null;
    }

    @Override
    public UserResponse getUserByUsername(String username) {
        log.warn("Fallback: Unable to get user by username {} - user-service unavailable", username);
        return null;
    }

    @Override
    public List<UserResponse> getUsersByCenter(Long centerId) {
        log.warn("Fallback: Unable to get users by center {} - user-service unavailable", centerId);
        return Collections.emptyList();
    }

    @Override
    public List<UserResponse> getUsersByRole(String roleName) {
        log.warn("Fallback: Unable to get users by role {} - user-service unavailable", roleName);
        return Collections.emptyList();
    }
}
