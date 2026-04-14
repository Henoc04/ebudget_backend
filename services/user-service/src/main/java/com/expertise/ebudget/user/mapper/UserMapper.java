package com.expertise.ebudget.user.mapper;

import com.expertise.ebudget.user.dto.RoleResponse;
import com.expertise.ebudget.user.dto.UserResponse;
import com.expertise.ebudget.user.entity.Permission;
import com.expertise.ebudget.user.entity.Role;
import com.expertise.ebudget.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        if (user == null) return null;

        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .fullName(user.getFullName())
                .active(user.getActive())
                .primaryCenterId(user.getPrimaryCenterId())
                .regionId(user.getRegionId())
                .assignedCenterIds(user.getAssignedCenterIds())
                .roles(user.getRoleNames())
                .permissions(user.getPermissionNames())
                .lastLogin(user.getLastLogin())
                .createdAt(user.getCreatedAt())
                .build();
    }

    public RoleResponse toRoleResponse(Role role) {
        if (role == null) return null;

        Set<String> permissionNames = new HashSet<>();
        if (role.getPermissions() != null) {
            permissionNames = role.getPermissions().stream()
                    .map(Permission::getName)
                    .collect(Collectors.toSet());
        }

        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .permissions(permissionNames)
                .build();
    }
}
