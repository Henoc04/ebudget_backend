package com.expertise.ebudget.budget.entity.center;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@FeignClient(
        name = "center-service",
        url = "${application.config.center-url}",
        fallback = CenterClientFallback.class
)
public interface CenterClient {

    @GetMapping
    List<CenterResponse> getAllCenters();

    @GetMapping("/{centerId}")
    Optional<CenterResponse> findById(@PathVariable("centerId") Long centerId);

    @PutMapping
    void updateCenter(CenterResponse request);

    @PatchMapping("/{centerId}/balance")
    void updateBalance(@PathVariable("centerId") Long centerId, @RequestBody BigDecimal newBalance);
}
