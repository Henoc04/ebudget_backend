package com.expertise.ebudget.user.service;

import com.expertise.ebudget.user.dto.UserCreateRequest;
import com.expertise.ebudget.user.dto.UserResponse;
import com.expertise.ebudget.user.dto.UserSyncRequest;
import com.expertise.ebudget.user.dto.UserUpdateRequest;
import com.expertise.ebudget.user.entity.Role;
import com.expertise.ebudget.user.entity.User;
import com.expertise.ebudget.user.exception.UserAlreadyExistsException;
import com.expertise.ebudget.user.mapper.UserMapper;
import com.expertise.ebudget.user.repository.RoleRepository;
import com.expertise.ebudget.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    /**
     * Create a new user by an administrator.
     * This method allows admins to create users with passwords.
     */
    @Transactional
    public UserResponse createUser(UserCreateRequest request) {
        log.info("Admin creating new user: {}", request.getUsername());

        // Check permissions - SUPER_ADMIN, ADMIN and REGISSEUR can create users
        if (!isSuperAdmin() && !isAdmin() && !isRegisseur()) {
            throw new AccessDeniedException("You don't have permission to create users");
        }

        // ADMIN can only create REGISSEUR and GESTIONNAIRE roles
        if (isAdmin() && !isSuperAdmin()) {
            Long adminRegionId = getCurrentAdminRegionId();
            if (request.getRegionId() == null && adminRegionId != null) {
                request.setRegionId(adminRegionId);
            }
        }

        // Check if username already exists
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UserAlreadyExistsException("Username already exists: " + request.getUsername());
        }

        // Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("Email already exists: " + request.getEmail());
        }

        String currentUsername = getCurrentUsername();

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .phone(request.getPhone())
                .active(true)
                .primaryCenterId(request.getPrimaryCenterId())
                .regionId(request.getRegionId())
                .assignedCenterIds(request.getAssignedCenterIds() != null
                        ? new HashSet<>(request.getAssignedCenterIds())
                        : new HashSet<>())
                .createdBy(currentUsername)
                .build();

        // Assign roles
        if (request.getRoleIds() != null && !request.getRoleIds().isEmpty()) {
            Set<Role> roles = request.getRoleIds().stream()
                    .map(roleId -> roleRepository.findById(roleId)
                            .orElseThrow(() -> new EntityNotFoundException("Role not found: " + roleId)))
                    .collect(Collectors.toSet());
            user.setRoles(roles);
        } else {
            // Assign default VIEWER role if no roles specified
            Role viewerRole = roleRepository.findByName("VIEWER")
                    .orElseThrow(() -> new RuntimeException("Default role VIEWER not found"));
            user.setRoles(Set.of(viewerRole));
        }

        User savedUser = userRepository.save(user);
        log.info("User created successfully by {}: {}", currentUsername, savedUser.getUsername());

        return userMapper.toResponse(savedUser);
    }

    /**
     * Synchronize user from authentication context.
     * Creates new user if not exists, or updates existing user.
     */
    @Transactional
    public UserResponse syncUser(UserSyncRequest request) {
        log.debug("Syncing user: {}", request.getUsername());

        Optional<User> existingUser = userRepository.findByUsername(request.getUsername());

        User user;
        if (existingUser.isPresent()) {
            user = updateExistingUser(existingUser.get(), request);
        } else {
            user = createNewUser(request);
        }

        return userMapper.toResponse(user);
    }

    private User createNewUser(UserSyncRequest request) {
        log.info("Creating new user: {}", request.getUsername());

        String currentUsername = getCurrentUsername();

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password("") // Password is managed by auth system
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .active(true)
                .primaryCenterId(request.getTenantId())
                .assignedCenterIds(request.getAccessibleCenterIds() != null
                    ? new HashSet<>(request.getAccessibleCenterIds())
                    : new HashSet<>())
                .lastLogin(LocalDateTime.now())
                .createdBy(currentUsername)
                .build();

        // Assign roles based on role names from request
        if (request.getRoles() != null && !request.getRoles().isEmpty()) {
            Set<Role> roles = request.getRoles().stream()
                    .map(roleName -> roleRepository.findByName(roleName).orElse(null))
                    .filter(role -> role != null)
                    .collect(Collectors.toSet());
            user.setRoles(roles);
        }

        return userRepository.save(user);
    }

    private User updateExistingUser(User user, UserSyncRequest request) {
        boolean updated = false;

        user.setLastLogin(LocalDateTime.now());

        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            user.setEmail(request.getEmail());
            updated = true;
        }

        if (request.getFirstName() != null && !request.getFirstName().equals(user.getFirstName())) {
            user.setFirstName(request.getFirstName());
            updated = true;
        }

        if (request.getLastName() != null && !request.getLastName().equals(user.getLastName())) {
            user.setLastName(request.getLastName());
            updated = true;
        }

        if (updated) {
            log.info("User updated: {}", user.getUsername());
        }

        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + id));

        // Check access
        if (!canAccessUser(user)) {
            throw new AccessDeniedException("You don't have access to this user");
        }

        return userMapper.toResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User not found with username: " + username));

        // Check access
        if (!canAccessUser(user)) {
            throw new AccessDeniedException("You don't have access to this user");
        }

        return userMapper.toResponse(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        List<User> users;

        if (isSuperAdmin()) {
            // SUPER_ADMIN can see all users
            log.debug("SUPER_ADMIN - returning all users");
            users = userRepository.findAll();
        } else if (isAdmin()) {
            Long regionId = getCurrentAdminRegionId();
            if (regionId != null) {
                log.debug("ADMIN {} - filtering users by regionId={}", getCurrentUsername(), regionId);
                users = userRepository.findByRegionId(regionId);
            } else {
                String currentUsername = getCurrentUsername();
                log.debug("ADMIN {} - no regionId, filtering by createdBy", currentUsername);
                users = userRepository.findByCreatedBy(currentUsername);
            }
        } else {
            // Others see all users (read-only)
            users = userRepository.findAll();
        }

        return users.stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getActiveUsers() {
        List<User> users = userRepository.findByActiveTrue();

        // Filter by createdBy for ADMIN (not SUPER_ADMIN)
        if (isAdmin() && !isSuperAdmin()) {
            String currentUsername = getCurrentUsername();
            users = users.stream()
                    .filter(u -> currentUsername.equals(u.getCreatedBy()))
                    .toList();
        }

        return users.stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getUsersByCenter(Long centerId) {
        return userRepository.findByAssignedCenter(centerId).stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getUsersByRole(String roleName) {
        List<User> users;

        if (isSuperAdmin()) {
            // SUPER_ADMIN can see all users with this role
            users = userRepository.findByRole(roleName);
        } else if (isAdmin() || isRegisseur()) {
            // ADMIN and REGISSEUR can only see users they created
            String currentUsername = getCurrentUsername();
            users = userRepository.findByRoleAndCreatedBy(roleName, currentUsername);
        } else {
            users = userRepository.findByRole(roleName);
        }

        return users.stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + id));

        // Check access
        if (!canModifyUser(user)) {
            throw new AccessDeniedException("You don't have permission to modify this user");
        }

        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName());
        }
        if (request.getActive() != null) {
            user.setActive(request.getActive());
        }
        if (request.getPrimaryCenterId() != null) {
            user.setPrimaryCenterId(request.getPrimaryCenterId());
        }
        if (request.getRegionId() != null) {
            user.setRegionId(request.getRegionId());
        }
        if (request.getAssignedCenterIds() != null) {
            user.setAssignedCenterIds(new HashSet<>(request.getAssignedCenterIds()));
        }
        if (request.getRoleIds() != null) {
            Set<Role> roles = request.getRoleIds().stream()
                    .map(roleId -> roleRepository.findById(roleId)
                            .orElseThrow(() -> new EntityNotFoundException("Role not found: " + roleId)))
                    .collect(Collectors.toSet());
            user.setRoles(roles);
        }

        User savedUser = userRepository.save(user);
        log.info("User updated: {}", savedUser.getUsername());

        return userMapper.toResponse(savedUser);
    }

    @Transactional
    public UserResponse assignCenterToUser(Long userId, Long centerId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + userId));

        // Check access
        if (!canModifyUser(user)) {
            throw new AccessDeniedException("You don't have permission to modify this user");
        }

        if (user.getAssignedCenterIds() == null) {
            user.setAssignedCenterIds(new HashSet<>());
        }
        user.getAssignedCenterIds().add(centerId);
        User savedUser = userRepository.save(user);

        log.info("Center {} assigned to user {}", centerId, user.getUsername());
        return userMapper.toResponse(savedUser);
    }

    @Transactional
    public UserResponse removeCenterFromUser(Long userId, Long centerId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + userId));

        // Check access
        if (!canModifyUser(user)) {
            throw new AccessDeniedException("You don't have permission to modify this user");
        }

        if (user.getAssignedCenterIds() != null) {
            user.getAssignedCenterIds().remove(centerId);
        }
        User savedUser = userRepository.save(user);

        log.info("Center {} removed from user {}", centerId, user.getUsername());
        return userMapper.toResponse(savedUser);
    }

    @Transactional
    public UserResponse assignRoleToUser(Long userId, Long roleId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + userId));
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundException("Role not found with id: " + roleId));

        // Check access
        if (!canModifyUser(user)) {
            throw new AccessDeniedException("You don't have permission to modify this user");
        }

        if (user.getRoles() == null) {
            user.setRoles(new HashSet<>());
        }
        user.getRoles().add(role);
        User savedUser = userRepository.save(user);

        log.info("Role {} assigned to user {}", role.getName(), user.getUsername());
        return userMapper.toResponse(savedUser);
    }

    @Transactional
    public UserResponse removeRoleFromUser(Long userId, Long roleId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + userId));

        // Check access
        if (!canModifyUser(user)) {
            throw new AccessDeniedException("You don't have permission to modify this user");
        }

        if (user.getRoles() != null) {
            user.getRoles().removeIf(r -> r.getId().equals(roleId));
        }
        User savedUser = userRepository.save(user);

        log.info("Role {} removed from user {}", roleId, user.getUsername());
        return userMapper.toResponse(savedUser);
    }

    @Transactional
    public void deactivateUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + id));

        // Check access
        if (!canModifyUser(user)) {
            throw new AccessDeniedException("You don't have permission to modify this user");
        }

        user.setActive(false);
        userRepository.save(user);
        log.info("User deactivated: {}", user.getUsername());
    }

    @Transactional
    public void activateUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + id));

        // Check access
        if (!canModifyUser(user)) {
            throw new AccessDeniedException("You don't have permission to modify this user");
        }

        user.setActive(true);
        userRepository.save(user);
        log.info("User activated: {}", user.getUsername());
    }

    /**
     * Returns users with the given role that have no region assigned yet.
     * Used to populate the manager dropdown when creating a region.
     */
    @Transactional(readOnly = true)
    public List<UserResponse> getAvailableUsersByRole(String roleName) {
        return userRepository.findByRoleAndRegionIdIsNull(roleName).stream()
                .map(userMapper::toResponse)
                .toList();
    }

    /**
     * Assigns a region to a user (called by center-service when a region manager is set).
     */
    @Transactional
    public void assignRegion(Long userId, Long regionId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + userId));
        user.setRegionId(regionId);
        userRepository.save(user);
        log.info("Region {} assigned to user {}", regionId, user.getUsername());
    }

    /**
     * Clears the region assignment of a user (called when a region manager is unset).
     */
    @Transactional
    public void unassignRegion(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + userId));
        user.setRegionId(null);
        userRepository.save(user);
        log.info("Region unassigned from user {}", user.getUsername());
    }

    // ============== Helper methods for access control ==============

    /**
     * Get the current authenticated username
     */
    private String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            return authentication.getName();
        }
        return "system";
    }

    /**
     * Check if current user has SUPER_ADMIN role
     */
    private boolean isSuperAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN") || a.getAuthority().equals("SUPER_ADMIN"));
    }

    /**
     * Check if current user has ADMIN role
     */
    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ADMIN")
                        || a.getAuthority().equals("ROLE_SUPER_ADMIN") || a.getAuthority().equals("SUPER_ADMIN"));
    }

    /**
     * Check if current user has REGISSEUR role
     */
    private boolean isRegisseur() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_REGISSEUR") || a.getAuthority().equals("REGISSEUR"));
    }

    /**
     * Get the regionId of the currently authenticated ADMIN by loading from DB.
     */
    private Long getCurrentAdminRegionId() {
        String username = getCurrentUsername();
        return userRepository.findByUsername(username)
                .map(User::getRegionId)
                .orElse(null);
    }

    /**
     * Check if current user can access a specific user.
     * - SUPER_ADMIN: can access all users
     * - ADMIN: can only access users they created
     * - Others: can access all (read-only)
     */
    private boolean canAccessUser(User user) {
        if (isSuperAdmin()) {
            return true;
        }

        if (isAdmin()) {
            Long adminRegionId = getCurrentAdminRegionId();
            if (adminRegionId != null && adminRegionId.equals(user.getRegionId())) {
                return true;
            }
            String currentUsername = getCurrentUsername();
            return currentUsername.equals(user.getCreatedBy());
        }

        // Others can read users
        return true;
    }

    /**
     * Check if current user can modify a specific user.
     * - SUPER_ADMIN: can modify all users
     * - ADMIN: can only modify users they created
     * - Others: cannot modify
     */
    private boolean canModifyUser(User user) {
        if (isSuperAdmin()) {
            return true;
        }

        // Any authenticated user can modify their own account (self-modification)
        String currentUsername = getCurrentUsername();
        if (currentUsername.equals(user.getUsername())) {
            return true;
        }

        if (isAdmin()) {
            Long adminRegionId = getCurrentAdminRegionId();
            if (adminRegionId != null && adminRegionId.equals(user.getRegionId())) {
                return true;
            }
            // Fallback: check createdBy for backwards compatibility
            return currentUsername.equals(user.getCreatedBy());
        }

        // REGISSEUR can modify users they created (their gestionnaires)
        if (isRegisseur()) {
            return currentUsername.equals(user.getCreatedBy());
        }

        return false;
    }
}
