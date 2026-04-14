package com.expertise.ebudget.user.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for assigning a center to a user.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CenterAssignmentRequest {

    @NotNull(message = "Center ID is required")
    private Long centerId;
}
