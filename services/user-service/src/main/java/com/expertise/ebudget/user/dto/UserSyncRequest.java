package com.expertise.ebudget.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/**
 * Request DTO for synchronizing a user.
 * This is called by other services when they receive an authenticated request.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSyncRequest {

    private Long userId;

    @NotBlank(message = "Username is required")
    private String username;

    private String email;
    private String firstName;
    private String lastName;
    private Long tenantId;
    private Set<String> roles;
    private Set<Long> accessibleCenterIds;
}
