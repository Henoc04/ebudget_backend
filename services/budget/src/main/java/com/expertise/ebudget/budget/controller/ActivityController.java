package com.expertise.ebudget.budget.controller;

import com.expertise.ebudget.budget.entity.activity.ActivityRequest;
import com.expertise.ebudget.budget.entity.activity.ActivityResponse;
import com.expertise.ebudget.budget.entity.subActivity.SubActivityResponse;
import com.expertise.ebudget.budget.service.ActivityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/v1/activities")
@Tag(name = "Activities", description = "Activity management API")
@PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_READ')")
public class ActivityController {

    private final ActivityService service;

    @PostMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_CREATE')")
    @Operation(summary = "Create an activity", description = "Creates a new activity for a budget")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Activity created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public ResponseEntity<Long> createActivity(@RequestBody @Valid ActivityRequest request) {
        return ResponseEntity.ok(service.createActivity(request));
    }

    @GetMapping
    @Operation(summary = "Get all activities", description = "Retrieves a list of all activities")
    @ApiResponse(responseCode = "200", description = "List of activities retrieved successfully")
    public ResponseEntity<List<ActivityResponse>> getAllActivities() {
        return ResponseEntity.ok(service.getAllActivities());
    }

    @DeleteMapping("/{activityId}")
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_DELETE')")
    @Operation(summary = "Delete an activity", description = "Deletes an activity by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Activity deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Activity not found")
    })
    public ResponseEntity<Void> deleteActivityById(
            @Parameter(description = "Activity ID") @PathVariable("activityId") Long activityId) {
        service.deleteActivityById(activityId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{activityId}/subactivities")
    @Operation(summary = "Get sub-activities by activity", description = "Retrieves all sub-activities for a specific activity")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of sub-activities retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Activity not found")
    })
    public ResponseEntity<List<SubActivityResponse>> getSubActivitiesByActivityId(
            @Parameter(description = "Activity ID") @PathVariable("activityId") Long activityId) {
        return ResponseEntity.ok(service.getSubActivitiesByActivityId(activityId));
    }

    @PutMapping
    @PreAuthorize("@permissionEvaluator.hasPermission('BUDGET_UPDATE')")
    @Operation(summary = "Update an activity", description = "Updates an existing activity")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Activity updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "404", description = "Activity not found")
    })
    public ResponseEntity<ActivityResponse> updateActivity(@RequestBody @Valid ActivityRequest request) {
        return ResponseEntity.ok(service.updateActivity(request));
    }
}
