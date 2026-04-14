package com.expertise.ebudget.budget.entity.center;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Component
public class CenterClientFallback implements CenterClient {

    private static final Logger log = LoggerFactory.getLogger(CenterClientFallback.class);

    @Override
    public List<CenterResponse> getAllCenters() {
        log.warn("Fallback triggered for getAllCenters. Center service is unavailable.");
        return List.of();
    }

    @Override
    public Optional<CenterResponse> findById(Long centerId) {
        log.warn("Fallback triggered for findById. Center service is unavailable. CenterId: {} — returning stub to allow degraded operation.", centerId);
        // Return a stub so budget operations are not blocked when center-service is temporarily down.
        // Security has already validated center access before reaching this point.
        return Optional.of(new CenterResponse(centerId, "Unknown", "", "", BigDecimal.ZERO, ""));
    }

    @Override
    public void updateCenter(CenterResponse request) {
        log.warn("Fallback triggered for updateCenter. Center service is unavailable.");
    }

    @Override
    public void updateBalance(Long centerId, java.math.BigDecimal newBalance) {
        log.warn("Fallback triggered for updateBalance centerId={}. Center service is unavailable.", centerId);
    }
}
