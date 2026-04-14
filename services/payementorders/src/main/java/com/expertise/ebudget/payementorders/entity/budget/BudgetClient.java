package com.expertise.ebudget.payementorders.entity.budget;

import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Optional;

@FeignClient(
        name = "budget-service",
        url = "${application.config.budget-url}",
        fallback = BudgetClientFallback.class
)
public interface BudgetClient {

    @GetMapping("/budgets/{budgetId}")
    Optional<BudgetResponse> findBudgetById(@PathVariable("budgetId") Long budgetId);

    @GetMapping("/budgets/center/{centerId}")
    List<BudgetResponse> findBudgetsByCenterId(@PathVariable("centerId") Long centerId);

    @GetMapping("/nomenclatures/{nomenclatureId}")
    Optional<BudgetResponse> findNomenclatureById(@PathVariable("nomenclatureId") Long nomenclatureId);

    @GetMapping("/subactivities/{subActivityId}")
    Optional<SubActivityResponse> findSubActivityById(@PathVariable("subActivityId") Long subActivityId);

    @PutMapping("/subactivities")
    void updatingSubActivity(@RequestBody @Valid SubActivityRequest request);
}
