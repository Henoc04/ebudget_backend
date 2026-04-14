package com.expertise.ebudget.user.dto.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    @JsonProperty("access_token")
    private String accessToken;

    @JsonProperty("refresh_token")
    private String refreshToken;

    @JsonProperty("token_type")
    @Builder.Default
    private String tokenType = "Bearer";

    @JsonProperty("expires_in")
    private Long expiresIn;

    @JsonProperty("user_id")
    private Long userId;

    private String username;
    private String email;

    @JsonProperty("full_name")
    private String fullName;

    private Set<String> roles;
    private Set<String> permissions;

    @JsonProperty("primary_center_id")
    private Long primaryCenterId;

    @JsonProperty("assigned_center_ids")
    private Set<Long> assignedCenterIds;
}
