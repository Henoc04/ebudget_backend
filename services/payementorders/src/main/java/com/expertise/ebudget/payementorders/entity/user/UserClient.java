package com.expertise.ebudget.payementorders.entity.user;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(
    name = "user-service",
    contextId = "userClient-paymentorders",
    url = "${user-service.url:}",
    fallback = UserClientFallback.class
)
public interface UserClient {

    @GetMapping("/api/v1/users/center/{centerId}")
    List<UserResponse> getUsersByCenter(@PathVariable("centerId") Long centerId);
}
