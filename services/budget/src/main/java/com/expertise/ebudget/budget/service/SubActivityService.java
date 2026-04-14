package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.activity.Activity;
import com.expertise.ebudget.budget.entity.budget.Budget;
import com.expertise.ebudget.budget.entity.budget.BudgetStatus;
import com.expertise.ebudget.budget.entity.financing.Financing;
import com.expertise.ebudget.budget.entity.financing.FinancingBalanceByBudget;
import com.expertise.ebudget.budget.entity.history.BudgetActionType;
import com.expertise.ebudget.budget.entity.nomenclature.Nomenclature;
import com.expertise.ebudget.budget.entity.nomenclature.NomenclatureBalanceByBudget;
import com.expertise.ebudget.budget.entity.subActivity.SubActivity;
import com.expertise.ebudget.budget.entity.subActivity.SubActivityRequest;
import com.expertise.ebudget.budget.entity.subActivity.SubActivityResponse;
import com.expertise.ebudget.budget.exception.ResourceNotFoundException;
import com.expertise.ebudget.budget.mapper.SubActivityMapper;
import com.expertise.ebudget.budget.repository.*;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@AllArgsConstructor
@Service
public class SubActivityService {

    private static final Logger log = LoggerFactory.getLogger(SubActivityService.class);

    private final SubActivityRepository repository;
    private final ActivityRepository activityRepository;
    private final FinancingRepository financingRepository;
    private final NomenclatureRepository nomenclatureRepository;
    private final BudgetRepository budgetRepository;
    private final SubActivityMapper mapper;
    private final BudgetHistoryService historyService;

    @Transactional
    public Long createSubActivity(@Valid SubActivityRequest request) {
        log.info("Creating sub-activity with name: {} for activity ID: {}", request.name(), request.activityId());
        var activity = findActivityById(request.activityId());
        var financing = findFinancingById(request.financingId());
        var nomenclature = findNomenclatureById(request.nomenclatureId());

        Budget budget = activity.getBudget();
        // Record history before adding sub-activity if budget is VALIDE
        if (budget.getStatus() == BudgetStatus.APPROVED) {
            historyService.recordHistoryBeforeModification(budget, BudgetActionType.SUBACTIVITY_ADDED, request.businessComment());
        }

        Long subActivityId = repository.save(mapper.toSubActivity(activity, financing, nomenclature, request)).getId();
        log.info("Sub-activity created with ID: {}", subActivityId);
        return subActivityId;
    }

    @Cacheable("subactivities")
    @Transactional(readOnly = true)
    public List<SubActivityResponse> getAllSubActivities() {
        log.debug("Fetching all sub-activities");
        return repository.findAll().stream()
                .map(mapper::fromSubActivity)
                .toList();
    }

    @Transactional(readOnly = true)
    public SubActivityResponse getSubActivityById(Long subActivityId) {
        log.debug("Fetching sub-activity with ID: {}", subActivityId);
        var subActivity = findSubActivityById(subActivityId);
        return mapper.fromSubActivity(subActivity);
    }

    @Transactional
    public SubActivityResponse updateSubActivity(@Valid SubActivityRequest request) {
        log.info("Updating sub-activity with ID: {}", request.id());
        var subActivity = findSubActivityById(request.id());
        var financing = findFinancingById(request.financingId());
        var nomenclature = findNomenclatureById(request.nomenclatureId());

        Budget budget = subActivity.getActivity().getBudget();
        // Record history before modifying sub-activity if budget is VALIDE
        if (budget.getStatus() == BudgetStatus.APPROVED) {
            historyService.recordHistoryBeforeModification(budget, BudgetActionType.SUBACTIVITY_MODIFIED, request.businessComment());
        }

        subActivity.setName(request.name());
        subActivity.setQuantity(request.quantity());
        subActivity.setFrequency(request.frequency());
        subActivity.setUnitCost(request.unitCost());
        subActivity.setNomenclature(nomenclature);
        subActivity.setFinancing(financing);

        if (request.paidFrequency() != null) {
            subActivity.setPaidFrequency(request.paidFrequency());
        }
        if (request.quantityPaid() != null) {
            subActivity.setQuantityPaid(request.quantityPaid());
        }
        if (request.actualUnitCost() != null) {
            subActivity.setActualUnitCost(request.actualUnitCost());
        }

        repository.save(subActivity);
        log.info("Sub-activity updated successfully: {}", request.id());
        return mapper.fromSubActivity(subActivity);
    }

    @Transactional
    public void deleteSubActivityById(Long subActivityId, String businessComment) {
        log.info("Deleting sub-activity with ID: {}", subActivityId);
        var subActivity = findSubActivityById(subActivityId);

        Budget budget = subActivity.getActivity().getBudget();
        // Record history before removing sub-activity if budget is VALIDE
        if (budget.getStatus() == BudgetStatus.APPROVED) {
            historyService.recordHistoryBeforeModification(budget, BudgetActionType.SUBACTIVITY_REMOVED, businessComment);
        }

        repository.deleteById(subActivityId);
        log.info("Sub-activity deleted successfully: {}", subActivityId);
    }

    @Transactional
    public void deleteSubActivityById(Long subActivityId) {
        deleteSubActivityById(subActivityId, null);
    }

    @Transactional(readOnly = true)
    public List<FinancingBalanceByBudget> getBalanceByFinancing(Long budgetId) {
        log.debug("Fetching financing balance for budget ID: {}", budgetId);
        findBudgetById(budgetId); // Validate budget exists
        return repository.getBalanceByBudget(budgetId);
    }

    @Transactional(readOnly = true)
    public List<NomenclatureBalanceByBudget> getNomenclatureBalanceByBudget(Long budgetId) {
        log.debug("Fetching nomenclature balance for budget ID: {}", budgetId);
        findBudgetById(budgetId); // Validate budget exists
        return repository.getNomenclatureBalanceByBudget(budgetId);
    }

    private SubActivity findSubActivityById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SubActivity", id));
    }

    private Activity findActivityById(Long id) {
        return activityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Activity", id));
    }

    private Financing findFinancingById(Long id) {
        return financingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Financing", id));
    }

    private Nomenclature findNomenclatureById(Long id) {
        return nomenclatureRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nomenclature", id));
    }

    private Budget findBudgetById(Long id) {
        return budgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Budget", id));
    }
}
