package com.expertise.ebudget.common.security.client;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/**
 * Request DTO for synchronizing a user.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSyncRequest {

    private Long userId;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private Long tenantId;
    private Set<String> roles;
    private Set<Long> accessibleCenterIds;
}
