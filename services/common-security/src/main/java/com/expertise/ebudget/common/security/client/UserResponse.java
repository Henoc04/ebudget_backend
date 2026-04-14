package com.expertise.ebudget.common.security.client;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * DTO for user information from user-service.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

    private Long id;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private String fullName;
    private Boolean active;
    private Long primaryCenterId;
    private Set<Long> assignedCenterIds;
    private Set<String> roles;
    private Set<String> permissions;
    private LocalDateTime lastLogin;
    private LocalDateTime createdAt;
}
