package com.expertise.ebudget.budget.entity.budget;

import com.expertise.ebudget.budget.entity.activity.ActivityResponse;

import java.time.LocalDateTime;
import java.util.List;

public record BudgetResponse(
        Long id,
        Integer year,
        String description,
        Long centerId,
        BudgetStatus status,
        Integer version,
        LocalDateTime submittedAt,
        LocalDateTime validatedAt,
        String validatedBy,
        List<ActivityResponse> activities,
        String signedDocumentName,
        LocalDateTime signedDocumentUploadedAt,
        String correctionComment,
        String correctionRequestedBy,
        LocalDateTime correctionRequestedAt
) {
}