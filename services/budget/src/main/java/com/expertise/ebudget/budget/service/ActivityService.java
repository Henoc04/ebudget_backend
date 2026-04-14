package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.activity.Activity;
import com.expertise.ebudget.budget.entity.activity.ActivityRequest;
import com.expertise.ebudget.budget.entity.activity.ActivityResponse;
import com.expertise.ebudget.budget.entity.budget.Budget;
import com.expertise.ebudget.budget.entity.budget.BudgetStatus;
import com.expertise.ebudget.budget.entity.history.BudgetActionType;
import com.expertise.ebudget.budget.entity.subActivity.SubActivityResponse;
import com.expertise.ebudget.budget.exception.ResourceNotFoundException;
import com.expertise.ebudget.budget.mapper.ActivityMapper;
import com.expertise.ebudget.budget.mapper.SubActivityMapper;
import com.expertise.ebudget.budget.repository.ActivityRepository;
import com.expertise.ebudget.budget.repository.BudgetRepository;
import com.expertise.ebudget.budget.repository.SubActivityRepository;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@AllArgsConstructor
@Service
public class ActivityService {

    private static final Logger log = LoggerFactory.getLogger(ActivityService.class);

    private final ActivityRepository repository;
    private final SubActivityRepository subActivityRepository;
    private final BudgetRepository budgetRepository;
    private final ActivityMapper mapper;
    private final SubActivityMapper subActivityMapper;
    private final BudgetHistoryService historyService;

    @Transactional
    public Long createActivity(@Valid ActivityRequest request) {
        log.info("Creating activity with name: {} for budget ID: {}", request.name(), request.budgetId());
        var budget = findBudgetById(request.budgetId());

        // Record history before adding activity if budget is VALIDE
        if (budget.getStatus() == BudgetStatus.APPROVED) {
            historyService.recordHistoryBeforeModification(budget, BudgetActionType.ACTIVITY_ADDED, request.businessComment());
        }

        Long activityId = repository.save(mapper.toActivity(budget, request)).getId();
        log.info("Activity created with ID: {}", activityId);
        return activityId;
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> getAllActivities() {
        log.debug("Fetching all activities");
        return repository.findAll().stream()
                .map(mapper::fromActivity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ActivityResponse getActivityById(Long activityId) {
        log.debug("Fetching activity with ID: {}", activityId);
        var activity = findActivityById(activityId);
        return mapper.fromActivity(activity);
    }

    @Transactional
    public ActivityResponse updateActivity(@Valid ActivityRequest request) {
        log.info("Updating activity with ID: {}", request.id());
        var activity = findActivityById(request.id());

        Budget budget = activity.getBudget();
        // Record history before modifying activity if budget is VALIDE
        if (budget.getStatus() == BudgetStatus.APPROVED) {
            historyService.recordHistoryBeforeModification(budget, BudgetActionType.ACTIVITY_MODIFIED, request.businessComment());
        }

        activity.setName(request.name());
        repository.save(activity);
        log.info("Activity updated successfully: {}", request.id());
        return mapper.fromActivity(activity);
    }

    @Transactional
    public void deleteActivityById(Long activityId, String businessComment) {
        log.info("Deleting activity with ID: {}", activityId);
        var activity = findActivityById(activityId);

        Budget budget = activity.getBudget();
        // Record history before removing activity if budget is VALIDE
        if (budget.getStatus() == BudgetStatus.APPROVED) {
            historyService.recordHistoryBeforeModification(budget, BudgetActionType.ACTIVITY_REMOVED, businessComment);
        }

        repository.delete(activity);
        log.info("Activity deleted successfully: {}", activityId);
    }

    @Transactional
    public void deleteActivityById(Long activityId) {
        deleteActivityById(activityId, null);
    }

    @Transactional(readOnly = true)
    public List<SubActivityResponse> getSubActivitiesByActivityId(Long activityId) {
        log.debug("Fetching sub-activities for activity ID: {}", activityId);
        findActivityById(activityId); // Validate activity exists
        return subActivityRepository.findByActivityId(activityId).stream()
                .map(subActivityMapper::fromSubActivity)
                .toList();
    }

    private Activity findActivityById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Activity", id));
    }

    private Budget findBudgetById(Long id) {
        return budgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Budget", id));
    }
}
