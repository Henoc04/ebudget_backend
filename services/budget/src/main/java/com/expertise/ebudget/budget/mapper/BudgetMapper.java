package com.expertise.ebudget.budget.mapper;

import com.expertise.ebudget.budget.entity.budget.Budget;
import com.expertise.ebudget.budget.entity.budget.BudgetRequest;
import com.expertise.ebudget.budget.entity.budget.BudgetResponse;
import com.expertise.ebudget.budget.entity.budget.BudgetStatus;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Optional;

@AllArgsConstructor
@Service
public class BudgetMapper {

    private final ActivityMapper activityMapper;

    public Budget toBudget(@Valid BudgetRequest request) {
        return Budget.builder()
                .year(request.year())
                .description(request.description())
                .centerId(request.centerId())
                .status(BudgetStatus.DRAFT)
                .build();
    }

    public BudgetResponse fromBudget(Budget budget) {
        return new BudgetResponse(
                budget.getId(),
                budget.getYear(),
                budget.getDescription(),
                budget.getCenterId(),
                budget.getStatus(),
                budget.getVersion(),
                budget.getSubmittedAt(),
                budget.getValidatedAt(),
                budget.getValidatedBy(),
                Optional.ofNullable(budget.getActivities())
                        .orElse(Collections.emptyList())
                        .stream()
                        .map(activityMapper::fromActivity)
                        .toList(),
                budget.getSignedDocumentName(),
                budget.getSignedDocumentUploadedAt(),
                budget.getCorrectionComment(),
                budget.getCorrectionRequestedBy(),
                budget.getCorrectionRequestedAt()
        );
    }
}
