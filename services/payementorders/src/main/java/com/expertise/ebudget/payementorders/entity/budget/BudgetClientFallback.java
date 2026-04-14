package com.expertise.ebudget.payementorders.entity.budget;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class BudgetClientFallback implements BudgetClient {

    private static final Logger log = LoggerFactory.getLogger(BudgetClientFallback.class);

    @Override
    public Optional<BudgetResponse> findBudgetById(Long budgetId) {
        log.warn("Fallback triggered for findBudgetById. Budget service is unavailable. BudgetId: {}", budgetId);
        return Optional.empty();
    }

    @Override
    public List<BudgetResponse> findBudgetsByCenterId(Long centerId) {
        log.warn("Fallback triggered for findBudgetsByCenterId. Budget service is unavailable. CenterId: {}", centerId);
        return List.of();
    }

    @Override
    public Optional<BudgetResponse> findNomenclatureById(Long nomenclatureId) {
        log.warn("Fallback triggered for findNomenclatureById. Budget service is unavailable. NomenclatureId: {}", nomenclatureId);
        return Optional.empty();
    }

    @Override
    public Optional<SubActivityResponse> findSubActivityById(Long subActivityId) {
        log.warn("Fallback triggered for findSubActivityById. Budget service is unavailable. SubActivityId: {}", subActivityId);
        return Optional.empty();
    }

    @Override
    public void updatingSubActivity(@Valid SubActivityRequest request) {
        log.warn("Fallback triggered for updatingSubActivity. Budget service is unavailable.");
    }
}
