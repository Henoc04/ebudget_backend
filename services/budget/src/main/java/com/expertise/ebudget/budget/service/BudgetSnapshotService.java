package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.activity.Activity;
import com.expertise.ebudget.budget.entity.budget.Budget;
import com.expertise.ebudget.budget.entity.history.BudgetSnapshot;
import com.expertise.ebudget.budget.entity.subActivity.SubActivity;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BudgetSnapshotService {

    private static final Logger log = LoggerFactory.getLogger(BudgetSnapshotService.class);
    private final ObjectMapper objectMapper;

    public BudgetSnapshot createSnapshot(Budget budget) {
        List<BudgetSnapshot.ActivitySnapshot> activitySnapshots = Optional.ofNullable(budget.getActivities())
                .orElse(Collections.emptyList())
                .stream()
                .map(this::createActivitySnapshot)
                .toList();

        return new BudgetSnapshot(
                budget.getId(),
                budget.getYear(),
                budget.getDescription(),
                budget.getCenterId(),
                budget.getStatus(),
                budget.getVersion(),
                activitySnapshots
        );
    }

    private BudgetSnapshot.ActivitySnapshot createActivitySnapshot(Activity activity) {
        List<BudgetSnapshot.SubActivitySnapshot> subActivitySnapshots = Optional.ofNullable(activity.getSubActivities())
                .orElse(Collections.emptyList())
                .stream()
                .map(this::createSubActivitySnapshot)
                .toList();

        return new BudgetSnapshot.ActivitySnapshot(
                activity.getId(),
                activity.getName(),
                subActivitySnapshots
        );
    }

    private BudgetSnapshot.SubActivitySnapshot createSubActivitySnapshot(SubActivity subActivity) {
        return new BudgetSnapshot.SubActivitySnapshot(
                subActivity.getId(),
                subActivity.getName(),
                subActivity.getQuantity(),
                subActivity.getFrequency(),
                subActivity.getUnitCost(),
                subActivity.getNomenclature() != null ? subActivity.getNomenclature().getId() : null,
                subActivity.getNomenclature() != null ? subActivity.getNomenclature().getName() : null,
                subActivity.getFinancing() != null ? subActivity.getFinancing().getId() : null,
                subActivity.getFinancing() != null ? subActivity.getFinancing().getName() : null,
                subActivity.getPaidFrequency(),
                subActivity.getQuantityPaid(),
                subActivity.getActualUnitCost()
        );
    }

    public String serializeSnapshot(BudgetSnapshot snapshot) {
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            log.error("Error serializing budget snapshot for budget ID: {}", snapshot.id(), e);
            throw new RuntimeException("Failed to serialize budget snapshot", e);
        }
    }

    public BudgetSnapshot deserializeSnapshot(String json) {
        try {
            return objectMapper.readValue(json, BudgetSnapshot.class);
        } catch (JsonProcessingException e) {
            log.error("Error deserializing budget snapshot", e);
            throw new RuntimeException("Failed to deserialize budget snapshot", e);
        }
    }

    public String createSnapshotJson(Budget budget) {
        return serializeSnapshot(createSnapshot(budget));
    }
}
