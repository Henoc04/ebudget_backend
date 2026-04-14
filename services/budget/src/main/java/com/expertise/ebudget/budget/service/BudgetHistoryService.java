package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.budget.Budget;
import com.expertise.ebudget.budget.entity.budget.BudgetStatus;
import com.expertise.ebudget.budget.entity.history.*;
import com.expertise.ebudget.budget.exception.ResourceNotFoundException;
import com.expertise.ebudget.budget.repository.BudgetHistoryRepository;
import com.expertise.ebudget.budget.repository.BudgetRepository;
import com.expertise.ebudget.budget.security.SecurityContextHelper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BudgetHistoryService {

    private static final Logger log = LoggerFactory.getLogger(BudgetHistoryService.class);

    private final BudgetHistoryRepository historyRepository;
    private final BudgetRepository budgetRepository;
    private final BudgetSnapshotService snapshotService;
    private final SecurityContextHelper securityContextHelper;

    @Transactional
    public void recordHistory(Budget budget, BudgetActionType actionType, String businessComment) {
        if (budget.getStatus() != BudgetStatus.APPROVED) {
            log.debug("Skipping history recording for budget {} - status is {}", budget.getId(), budget.getStatus());
            return;
        }

        Integer nextVersion = historyRepository.findMaxVersionByBudgetId(budget.getId()) + 1;

        BudgetHistory history = BudgetHistory.builder()
                .budget(budget)
                .budgetYear(budget.getYear())
                .centerId(budget.getCenterId())
                .snapshotJson(snapshotService.createSnapshotJson(budget))
                .modifiedAt(LocalDateTime.now())
                .modifiedBy(securityContextHelper.getCurrentUsernameOrDefault())
                .modifiedByUserId(securityContextHelper.getCurrentUserIdOrDefault())
                .actionType(actionType)
                .businessComment(businessComment)
                .version(nextVersion)
                .build();

        historyRepository.save(history);
        log.info("Recorded history for budget {} - action: {}, version: {}", budget.getId(), actionType, nextVersion);
    }

    @Transactional
    public void recordHistoryBeforeModification(Budget budget, BudgetActionType actionType, String businessComment) {
        if (budget.getStatus() != BudgetStatus.APPROVED) {
            log.debug("Skipping pre-modification history for budget {} - status is {}", budget.getId(), budget.getStatus());
            return;
        }

        recordHistory(budget, actionType, businessComment);
    }

    public List<BudgetHistoryResponse> getHistoryByBudgetId(Long budgetId) {
        validateBudgetExists(budgetId);
        return historyRepository.findByBudgetIdOrderByModifiedAtDesc(budgetId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public Page<BudgetHistoryResponse> getHistoryByBudgetIdPaginated(Long budgetId, Pageable pageable) {
        validateBudgetExists(budgetId);
        return historyRepository.findByBudgetIdOrderByModifiedAtDesc(budgetId, pageable)
                .map(this::toResponse);
    }

    public BudgetHistoryResponse getHistoryByVersion(Long budgetId, Integer version) {
        validateBudgetExists(budgetId);
        BudgetHistory history = historyRepository.findByBudgetIdAndVersion(budgetId, version)
                .orElseThrow(() -> new ResourceNotFoundException("BudgetHistory version " + version));
        return toResponse(history);
    }

    public Map<String, BudgetSnapshot> compareVersions(Long budgetId, Integer version1, Integer version2) {
        validateBudgetExists(budgetId);
        List<BudgetHistory> histories = historyRepository.findByBudgetIdAndVersions(budgetId, version1, version2);

        if (histories.size() != 2) {
            throw new ResourceNotFoundException("BudgetHistory versions " +  version1 + " and " + version2);
        }

        BudgetSnapshot snapshot1 = snapshotService.deserializeSnapshot(histories.get(0).getSnapshotJson());
        BudgetSnapshot snapshot2 = snapshotService.deserializeSnapshot(histories.get(1).getSnapshotJson());

        return Map.of(
                "version_" + version1, snapshot1,
                "version_" + version2, snapshot2
        );
    }

    @Transactional
    public BudgetHistoryResponse restoreVersion(Long budgetId, Integer version, String businessComment) {
        Budget budget = budgetRepository.findById(budgetId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget", budgetId));

        BudgetHistory historyToRestore = historyRepository.findByBudgetIdAndVersion(budgetId, version)
                .orElseThrow(() -> new ResourceNotFoundException("BudgetHistory version " +  version));

        // Record current state before restoration
        if (budget.getStatus() == BudgetStatus.APPROVED) {
            recordHistory(budget, BudgetActionType.RESTORATION,
                    "State before restoring to version " + version + ". " + (businessComment != null ? businessComment : ""));
        }

        BudgetSnapshot snapshotToRestore = snapshotService.deserializeSnapshot(historyToRestore.getSnapshotJson());

        // Restore budget basic fields
        budget.setYear(snapshotToRestore.year());
        budget.setDescription(snapshotToRestore.description());
        budget.setCenterId(snapshotToRestore.centerId());

        budgetRepository.save(budget);

        log.info("Restored budget {} to version {}", budgetId, version);

        return toResponse(historyToRestore);
    }

    public long getHistoryCount(Long budgetId) {
        validateBudgetExists(budgetId);
        return historyRepository.countByBudgetId(budgetId);
    }

    private void validateBudgetExists(Long budgetId) {
        if (!budgetRepository.existsById(budgetId)) {
            throw new ResourceNotFoundException("Budget", budgetId);
        }
    }

    private BudgetHistoryResponse toResponse(BudgetHistory history) {
        BudgetSnapshot snapshot = snapshotService.deserializeSnapshot(history.getSnapshotJson());
        return new BudgetHistoryResponse(
                history.getId(),
                history.getBudget().getId(),
                history.getBudgetYear(),
                history.getCenterId(),
                snapshot,
                history.getModifiedAt(),
                history.getModifiedBy(),
                history.getModifiedByUserId(),
                history.getActionType(),
                history.getBusinessComment(),
                history.getVersion()
        );
    }
}
