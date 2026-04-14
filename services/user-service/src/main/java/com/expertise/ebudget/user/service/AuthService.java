package com.expertise.ebudget.user.service;

import com.expertise.ebudget.user.dto.auth.*;
import com.expertise.ebudget.user.entity.RefreshToken;
import com.expertise.ebudget.user.entity.Role;
import com.expertise.ebudget.user.entity.User;
import com.expertise.ebudget.user.exception.AuthenticationException;
import com.expertise.ebudget.user.exception.TokenRefreshException;
import com.expertise.ebudget.user.exception.UserAlreadyExistsException;
import com.expertise.ebudget.user.repository.RefreshTokenRepository;
import com.expertise.ebudget.user.repository.RoleRepository;
import com.expertise.ebudget.user.repository.UserRepository;
import com.expertise.ebudget.user.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Value("${auth.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${auth.max-sessions:5}")
    private int maxSessions;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering new user: {}", request.getUsername());

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UserAlreadyExistsException("Username already exists: " + request.getUsername());
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("Email already exists: " + request.getEmail());
        }

        // Get default role (VIEWER)
        Role defaultRole = roleRepository.findByName("VIEWER")
                .orElseThrow(() -> new RuntimeException("Default role VIEWER not found"));

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .phone(request.getPhone())
                .active(true)
                .emailVerified(false)
                .roles(Set.of(defaultRole))
                .assignedCenterIds(new HashSet<>())
                .build();

        User savedUser = userRepository.save(user);
        log.info("User registered successfully: {}", savedUser.getUsername());

        return generateAuthResponse(savedUser, null);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        log.info("Login attempt for user: {}", request.getUsername());

        User user = userRepository.findByUsername(request.getUsername())
                .or(() -> userRepository.findByEmail(request.getUsername()))
                .orElseThrow(() -> new AuthenticationException("Invalid credentials"));

        // Check if account is locked
        if (!user.isAccountNonLocked()) {
            throw new LockedException("Account is locked. Please try again later.");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(user.getUsername(), request.getPassword())
            );

            // Reset failed attempts on successful login
            if (user.getFailedLoginAttempts() > 0) {
                user.setFailedLoginAttempts(0);
                user.setAccountLocked(false);
                user.setLockTime(null);
            }

            user.setLastLogin(LocalDateTime.now());
            userRepository.save(user);

            // Limit active sessions
            long activeSessions = refreshTokenRepository.countActiveTokensByUser(user, Instant.now());
            if (activeSessions >= maxSessions) {
                refreshTokenRepository.revokeAllUserTokens(user);
            }

            String deviceInfo = httpRequest.getHeader("User-Agent");
            String ipAddress = getClientIp(httpRequest);

            log.info("User logged in successfully: {}", user.getUsername());
            return generateAuthResponse(user, createRefreshToken(user, deviceInfo, ipAddress));

        } catch (BadCredentialsException e) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= maxFailedAttempts) {
                user.setAccountLocked(true);
                user.setLockTime(LocalDateTime.now());
                userRepository.save(user);
                log.warn("Account locked for user: {} after {} failed attempts", user.getUsername(), attempts);
                throw new LockedException("Compte verrouillé après " + maxFailedAttempts + " tentatives. Réessayez dans 30 minutes.");
            }
            userRepository.save(user);
            log.warn("Failed login attempt {} for user: {}", attempts, user.getUsername());
            throw new AuthenticationException("Identifiants incorrects. " + (maxFailedAttempts - attempts) + " tentative(s) restante(s).");
        } catch (DisabledException e) {
            throw new AuthenticationException("Account is disabled");
        }
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String requestToken = request.getRefreshToken();

        RefreshToken refreshToken = refreshTokenRepository.findByToken(requestToken)
                .orElseThrow(() -> new TokenRefreshException("Invalid refresh token"));

        if (!refreshToken.isValid()) {
            refreshTokenRepository.delete(refreshToken);
            throw new TokenRefreshException("Refresh token is expired or revoked");
        }

        User user = refreshToken.getUser();

        // Revoke old token
        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);

        // Generate new tokens
        RefreshToken newRefreshToken = createRefreshToken(user, refreshToken.getDeviceInfo(), refreshToken.getIpAddress());

        log.info("Token refreshed for user: {}", user.getUsername());
        return generateAuthResponse(user, newRefreshToken);
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.findByToken(refreshToken)
                .ifPresent(token -> {
                    token.setRevoked(true);
                    refreshTokenRepository.save(token);
                    log.info("User logged out: {}", token.getUser().getUsername());
                });
    }

    @Transactional
    public void logoutAll(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        refreshTokenRepository.revokeAllUserTokens(user);
        log.info("All sessions revoked for user: {}", user.getUsername());
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new AuthenticationException("Current password is incorrect");
        }

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("New password and confirmation do not match");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordChangedAt(LocalDateTime.now());
        userRepository.save(user);

        // Revoke all refresh tokens
        refreshTokenRepository.revokeAllUserTokens(user);

        log.info("Password changed for user: {}", user.getUsername());
    }

    private RefreshToken createRefreshToken(User user, String deviceInfo, String ipAddress) {
        RefreshToken refreshToken = RefreshToken.builder()
                .token(UUID.randomUUID().toString())
                .user(user)
                .expiresAt(Instant.now().plusMillis(jwtService.getRefreshTokenExpiration()))
                .createdAt(Instant.now())
                .deviceInfo(deviceInfo)
                .ipAddress(ipAddress)
                .revoked(false)
                .build();

        return refreshTokenRepository.save(refreshToken);
    }

    private AuthResponse generateAuthResponse(User user, RefreshToken refreshToken) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshTokenStr = refreshToken != null ? refreshToken.getToken() : jwtService.generateRefreshToken(user);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshTokenStr)
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessTokenExpiration() / 1000)
                .userId(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .roles(user.getRoleNames())
                .permissions(user.getPermissionNames())
                .primaryCenterId(user.getPrimaryCenterId())
                .assignedCenterIds(user.getAssignedCenterIds())
                .build();
    }

    private void handleFailedLogin(User user) {
        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);

        if (attempts >= maxFailedAttempts) {
            user.setAccountLocked(true);
            user.setLockTime(LocalDateTime.now());
            log.warn("Account locked due to {} failed attempts: {}", attempts, user.getUsername());
        }

        userRepository.save(user);
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
