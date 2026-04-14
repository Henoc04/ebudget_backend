package com.expertise.ebudget.user.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/**
 * Request DTO for updating application-specific user data.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateRequest {

    private String firstName;
    private String lastName;
    private Boolean active;
    private Long primaryCenterId;
    private Long regionId;
    private Set<Long> assignedCenterIds;
    private Set<Long> roleIds;
}
