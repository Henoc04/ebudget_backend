package com.expertise.ebudget.center.security;

import com.expertise.ebudget.center.repository.CenterRepository;
import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Permission evaluator for Center service.
 * Implements owner-based access control:
 * - SUPER_ADMIN: Full access to all centers and users
 * - ADMIN: Can only access centers and managers they created
 * - MANAGER: Can access their assigned centers
 * - Others: Based on assigned centers
 */
@Slf4j
@Component("permissionEvaluator")
@RequiredArgsConstructor
public class CenterPermissionEvaluator {

    private static final String SUPER_ADMIN = "SUPER_ADMIN";
    private static final String ADMIN = "ADMIN";
    private static final String REGISSEUR = "REGISSEUR";
    private static final String MANAGER = "MANAGER";
    private static final String GESTIONNAIRE = "GESTIONNAIRE";

    private final CenterRepository centerRepository;

    /**
     * Check if current user can create a center.
     * Only REGISSEUR, ADMIN and SUPER_ADMIN can create centers.
     */
    public boolean canCreateCenter() {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            return false;
        }
        return context.hasRole(SUPER_ADMIN) || context.hasRole(ADMIN) || context.hasRole(REGISSEUR);
    }

    /**
     * Check if current user can read centers.
     * All authenticated users can read (filtered by their permissions in the service).
     */
    public boolean canReadCenters() {
        SecurityContext context = SecurityContextHolder.getContext();
        return context != null;
    }

    /**
     * Check if current user can access a specific center.
     * - SUPER_ADMIN: can access all centers
     * - ADMIN: can only access centers they created
     * - Others: can only access their assigned centers
     */
    public boolean canAccessCenter(Long centerId) {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            log.warn("No security context found when checking center access");
            return false;
        }

        // SUPER_ADMIN and REGISSEUR can access all centers
        if (context.hasRole(SUPER_ADMIN) || context.hasRole(REGISSEUR)) {
            log.debug("{} {} can access center {}", context.hasRole(SUPER_ADMIN) ? SUPER_ADMIN : REGISSEUR, context.getUsername(), centerId);
            return true;
        }

        // ADMIN can access centers in their region
        if (context.hasRole(ADMIN)) {
            Long adminRegionId = context.getRegionId();
            if (adminRegionId != null) {
                // Check if the center belongs to the admin's region
                return centerRepository.findById(centerId)
                        .map(c -> c.getRegion() != null && adminRegionId.equals(c.getRegion().getId()))
                        .orElse(false);
            }
            // Fallback: createdBy check for admins without regionId
            String currentUsername = context.getUsername();
            boolean canAccess = centerRepository.existsByIdAndCreatedBy(centerId, currentUsername);
            log.debug("ADMIN {} {} access center {} (createdBy fallback)", currentUsername, canAccess ? "CAN" : "CANNOT", centerId);
            return canAccess;
        }

        // Others check accessible centers from their context
        boolean canAccess = context.canAccessCenter(centerId);
        log.debug("User {} {} access center {}",
                context.getUsername(),
                canAccess ? "CAN" : "CANNOT",
                centerId);

        return canAccess;
    }

    /**
     * Check if current user can update a center.
     * - SUPER_ADMIN: can update any center
     * - ADMIN: can only update centers they created
     * - REGISSEUR: can update any center
     * - MANAGER: can update their assigned centers
     */
    public boolean canUpdateCenter(Long centerId) {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            return false;
        }

        // SUPER_ADMIN and REGISSEUR can update any center
        if (context.hasRole(SUPER_ADMIN) || context.hasRole(REGISSEUR)) {
            return true;
        }

        // ADMIN can update centers in their region
        if (context.hasRole(ADMIN)) {
            Long adminRegionId = context.getRegionId();
            if (adminRegionId != null) {
                return centerRepository.findById(centerId)
                        .map(c -> c.getRegion() != null && adminRegionId.equals(c.getRegion().getId()))
                        .orElse(false);
            }
            return centerRepository.existsByIdAndCreatedBy(centerId, context.getUsername());
        }

        // Managers can update their assigned centers
        if (context.hasRole(MANAGER)) {
            return context.canAccessCenter(centerId);
        }

        // Gestionnaires can credit their assigned centers (recipe validation)
        if (context.hasRole(GESTIONNAIRE)) {
            return context.canAccessCenter(centerId);
        }

        return false;
    }

    /**
     * Check if current user can delete a center.
     * - SUPER_ADMIN: can delete any center
     * - ADMIN: can only delete centers they created
     */
    public boolean canDeleteCenter(Long centerId) {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            return false;
        }

        // SUPER_ADMIN and REGISSEUR can delete any center
        if (context.hasRole(SUPER_ADMIN) || context.hasRole(REGISSEUR)) {
            return true;
        }

        // ADMIN can delete centers in their region
        if (context.hasRole(ADMIN)) {
            Long adminRegionId = context.getRegionId();
            if (adminRegionId != null) {
                return centerRepository.findById(centerId)
                        .map(c -> c.getRegion() != null && adminRegionId.equals(c.getRegion().getId()))
                        .orElse(false);
            }
            return centerRepository.existsByIdAndCreatedBy(centerId, context.getUsername());
        }

        return false;
    }

    /**
     * Only SUPER_ADMIN can create/manage regions.
     */
    public boolean canManageRegions() {
        SecurityContext context = SecurityContextHolder.getContext();
        return context != null && context.hasRole(SUPER_ADMIN);
    }

    /**
     * Check if current user is a SUPER_ADMIN
     */
    public boolean isSuperAdmin() {
        return canManageRegions();
    }

    /**
     * Check if current user is an ADMIN (includes SUPER_ADMIN)
     */
    public boolean isAdmin() {
        SecurityContext context = SecurityContextHolder.getContext();
        return context != null && (context.hasRole(ADMIN) || context.hasRole(SUPER_ADMIN));
    }
}
