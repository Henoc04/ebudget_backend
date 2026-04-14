package com.expertise.ebudget.user.controller;

import com.expertise.ebudget.user.dto.CenterAssignmentRequest;
import com.expertise.ebudget.user.dto.RoleAssignmentRequest;
import com.expertise.ebudget.user.dto.UserCreateRequest;
import com.expertise.ebudget.user.dto.UserResponse;
import com.expertise.ebudget.user.dto.UserSyncRequest;
import com.expertise.ebudget.user.dto.UserUpdateRequest;
import com.expertise.ebudget.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User management API")
public class UserController {

    private final UserService userService;

    @PostMapping
    @PreAuthorize("hasAnyRole('REGISSEUR','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Create user", description = "Creates a new user (Régisseur/Admin only)")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody UserCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
    }

    @PostMapping("/sync")
    @Operation(summary = "Sync user", description = "Creates or updates a user from authentication context")
    public ResponseEntity<UserResponse> syncUser(@Valid @RequestBody UserSyncRequest request) {
        return ResponseEntity.ok(userService.syncUser(request));
    }

    @GetMapping
    @Operation(summary = "Get all users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/active")
    @Operation(summary = "Get all active users")
    public ResponseEntity<List<UserResponse>> getActiveUsers() {
        return ResponseEntity.ok(userService.getActiveUsers());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @GetMapping("/username/{username}")
    @Operation(summary = "Get user by username")
    public ResponseEntity<UserResponse> getUserByUsername(@PathVariable String username) {
        return ResponseEntity.ok(userService.getUserByUsername(username));
    }

    @GetMapping("/center/{centerId}")
    @Operation(summary = "Get users by center")
    public ResponseEntity<List<UserResponse>> getUsersByCenter(@PathVariable Long centerId) {
        return ResponseEntity.ok(userService.getUsersByCenter(centerId));
    }

    @GetMapping("/role/{roleName}")
    @Operation(summary = "Get users by role")
    public ResponseEntity<List<UserResponse>> getUsersByRole(@PathVariable String roleName) {
        return ResponseEntity.ok(userService.getUsersByRole(roleName));
    }

    @GetMapping("/role/{roleName}/available")
    @Operation(summary = "Get users by role with no region assigned")
    public ResponseEntity<List<UserResponse>> getAvailableUsersByRole(@PathVariable String roleName) {
        return ResponseEntity.ok(userService.getAvailableUsersByRole(roleName));
    }

    @PatchMapping("/{id}/region/{regionId}")
    @Operation(summary = "Assign a region to a user")
    public ResponseEntity<Void> assignRegion(@PathVariable Long id, @PathVariable Long regionId) {
        userService.assignRegion(id, regionId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/region")
    @Operation(summary = "Remove region assignment from a user")
    public ResponseEntity<Void> unassignRegion(@PathVariable Long id) {
        userService.unassignRegion(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('REGISSEUR','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Update user")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserUpdateRequest request) {
        return ResponseEntity.ok(userService.updateUser(id, request));
    }

    @PostMapping("/{userId}/centers")
    @PreAuthorize("hasAnyRole('REGISSEUR','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Assign center to user (with body)")
    public ResponseEntity<UserResponse> assignCenterWithBody(
            @PathVariable Long userId,
            @Valid @RequestBody CenterAssignmentRequest request) {
        return ResponseEntity.ok(userService.assignCenterToUser(userId, request.getCenterId()));
    }

    @PostMapping("/{userId}/centers/{centerId}")
    @PreAuthorize("hasAnyRole('REGISSEUR','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Assign center to user (with path)")
    public ResponseEntity<UserResponse> assignCenter(
            @PathVariable Long userId,
            @PathVariable Long centerId) {
        return ResponseEntity.ok(userService.assignCenterToUser(userId, centerId));
    }

    @DeleteMapping("/{userId}/centers/{centerId}")
    @PreAuthorize("hasAnyRole('REGISSEUR','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Remove center from user")
    public ResponseEntity<UserResponse> removeCenter(
            @PathVariable Long userId,
            @PathVariable Long centerId) {
        return ResponseEntity.ok(userService.removeCenterFromUser(userId, centerId));
    }

    @PostMapping("/{userId}/roles")
    @PreAuthorize("hasAnyRole('REGISSEUR','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Assign role to user (with body)")
    public ResponseEntity<UserResponse> assignRoleWithBody(
            @PathVariable Long userId,
            @Valid @RequestBody RoleAssignmentRequest request) {
        return ResponseEntity.ok(userService.assignRoleToUser(userId, request.getRoleId()));
    }

    @PostMapping("/{userId}/roles/{roleId}")
    @PreAuthorize("hasAnyRole('REGISSEUR','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Assign role to user (with path)")
    public ResponseEntity<UserResponse> assignRole(
            @PathVariable Long userId,
            @PathVariable Long roleId) {
        return ResponseEntity.ok(userService.assignRoleToUser(userId, roleId));
    }

    @DeleteMapping("/{userId}/roles/{roleId}")
    @PreAuthorize("hasAnyRole('REGISSEUR','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Remove role from user")
    public ResponseEntity<UserResponse> removeRole(
            @PathVariable Long userId,
            @PathVariable Long roleId) {
        return ResponseEntity.ok(userService.removeRoleFromUser(userId, roleId));
    }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasAnyRole('REGISSEUR','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Deactivate user")
    public ResponseEntity<Void> deactivateUser(@PathVariable Long id) {
        userService.deactivateUser(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAnyRole('REGISSEUR','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "Activate user")
    public ResponseEntity<Void> activateUser(@PathVariable Long id) {
        userService.activateUser(id);
        return ResponseEntity.noContent().build();
    }
}
