package com.expertise.ebudget.payementorders.entity.user;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Slf4j
@Component
public class UserClientFallback implements UserClient {

    @Override
    public List<UserResponse> getUsersByCenter(Long centerId) {
        log.warn("Fallback: Unable to get users for center {} - user-service unavailable", centerId);
        return Collections.emptyList();
    }
}
