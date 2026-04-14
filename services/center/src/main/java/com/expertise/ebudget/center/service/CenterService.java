package com.expertise.ebudget.center.service;

import com.expertise.ebudget.center.entity.Center;
import com.expertise.ebudget.center.entity.CenterRequest;
import com.expertise.ebudget.center.entity.CenterResponse;
import com.expertise.ebudget.center.entity.Region;
import com.expertise.ebudget.center.exception.ResourceNotFoundException;
import com.expertise.ebudget.center.mapper.CenterMapper;
import com.expertise.ebudget.center.repository.CenterRepository;
import com.expertise.ebudget.center.repository.RegionRepository;
import com.expertise.ebudget.common.security.annotation.Auditable;
import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Set;

@Service
@AllArgsConstructor
public class CenterService {

    private static final Logger log = LoggerFactory.getLogger(CenterService.class);
    private static final String CENTER_RESOURCE = "Center";

    private final CenterRepository repository;
    private final CenterMapper mapper;
    private final RegionRepository regionRepository;

    @Auditable(action = "CREATE", resource = "CENTER", logRequest = true, description = "Create new cost center")
    public Long createCenter(@Valid CenterRequest request) {
        log.info("Creating center with name: {}", request.name());

        SecurityContext context = SecurityContextHolder.getContext();
        String currentUsername = context != null ? context.getUsername() : "system";

        Region region;
        if (request.regionId() != null) {
            region = regionRepository.findById(request.regionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Région", request.regionId()));
        } else if (context != null && (context.hasRole("REGISSEUR") || (context.hasRole("ADMIN") && !context.hasRole("SUPER_ADMIN"))) && context.getRegionId() != null) {
            region = regionRepository.findById(context.getRegionId()).orElse(null);
        } else {
            region = null;
        }

        Center center = mapper.toCenter(request, region);
        center.setCreatedBy(currentUsername);

        Long centerId = repository.save(center).getId();
        log.info("Center created with ID: {} by user: {}", centerId, currentUsername);
        return centerId;
    }

    @Transactional(readOnly = true)
    public List<CenterResponse> getAllCenters() {
        log.info("Fetching all centers");
        SecurityContext context = SecurityContextHolder.getContext();

        List<Center> centers;

        if (context == null) {
            log.warn("No security context found");
            return List.of();
        }

        // SUPER_ADMIN can see all centers
        if (context.hasRole("SUPER_ADMIN")) {
            log.debug("SUPER_ADMIN user {} - returning all centers", context.getUsername());
            centers = repository.findAll();
        }
        // ADMIN sees centers in their region
        else if (context.hasRole("ADMIN")) {
            Long regionId = context.getRegionId();
            if (regionId != null) {
                log.debug("ADMIN user {} - filtering centers by regionId={}", context.getUsername(), regionId);
                centers = repository.findByRegionId(regionId);
            } else {
                String currentUsername = context.getUsername();
                log.debug("ADMIN user {} - no regionId, filtering by createdBy", currentUsername);
                centers = repository.findByCreatedBy(currentUsername);
            }
        }
        // Other users (MANAGER, etc.) see only their assigned centers
        else {
            Set<Long> accessibleCenterIds = context.getAccessibleCenterIds();
            if (accessibleCenterIds != null && !accessibleCenterIds.isEmpty()) {
                centers = repository.findAll().stream()
                        .filter(center -> accessibleCenterIds.contains(center.getId()))
                        .toList();
                log.debug("Filtered centers for user {}: {} centers accessible",
                        context.getUsername(), centers.size());
            } else {
                log.warn("User {} has no accessible centers", context.getUsername());
                return List.of();
            }
        }

        return centers.stream()
                .map(mapper::fromCenter)
                .toList();
    }

    @Transactional(readOnly = true)
    public CenterResponse getCenter(Long id) {
        log.debug("Fetching center with ID: {}", id);
        SecurityContext context = SecurityContextHolder.getContext();

        Center center = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(CENTER_RESOURCE, id));

        // Verify access
        if (context != null && !canAccessCenter(context, center)) {
            log.warn("User {} denied access to center {}", context.getUsername(), id);
            throw new AccessDeniedException("You don't have access to this center");
        }

        return mapper.fromCenter(center);
    }

    @Auditable(action = "UPDATE", resource = "CENTER", logRequest = true, description = "Update cost center")
    public CenterResponse update(@Valid CenterRequest request) {
        log.info("Updating center with ID: {}", request.id());
        SecurityContext context = SecurityContextHolder.getContext();

        Center center = repository.findById(request.id())
                .orElseThrow(() -> new ResourceNotFoundException(CENTER_RESOURCE, request.id()));

        // Verify access
        if (context != null && !canAccessCenter(context, center)) {
            log.warn("User {} denied access to update center {}", context.getUsername(), request.id());
            throw new AccessDeniedException("You don't have access to modify this center");
        }

        Region region = request.regionId() != null
                ? regionRepository.findById(request.regionId())
                        .orElseThrow(() -> new ResourceNotFoundException("Région", request.regionId()))
                : null;

        center.setName(request.name());
        center.setLocation(request.location());
        center.setManager(request.manager());
        center.setAmount(request.amount());
        center.setRegion(region);
        if (request.type() != null) center.setType(request.type());
        if (request.managerId() != null) center.setManagerId(request.managerId());
        repository.save(center);
        log.info("Center updated successfully: {}", request.id());
        return mapper.fromCenter(center);
    }

    @Transactional
    @Auditable(action = "DELETE", resource = "CENTER", description = "Delete cost center")
    public void deleteCenterById(Long id) {
        log.info("Deleting center with ID: {}", id);
        SecurityContext context = SecurityContextHolder.getContext();

        Center center = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(CENTER_RESOURCE, id));

        // Verify access
        if (context != null && !canAccessCenter(context, center)) {
            log.warn("User {} denied access to delete center {}", context.getUsername(), id);
            throw new AccessDeniedException("You don't have access to delete this center");
        }

        repository.deleteById(center.getId());
        log.info("Center deleted successfully: {}", id);
    }

    @Transactional(readOnly = true)
    public List<CenterResponse> getCentersByRegion(Long regionId) {
        return repository.findByRegionId(regionId).stream()
                .map(mapper::fromCenter)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CenterResponse> getCentersByType(com.expertise.ebudget.center.entity.StructureType type) {
        return repository.findByType(type).stream()
                .map(mapper::fromCenter)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CenterResponse> getCentersByRegionAndType(Long regionId, com.expertise.ebudget.center.entity.StructureType type) {
        return repository.findByRegionIdAndType(regionId, type).stream()
                .map(mapper::fromCenter)
                .toList();
    }

    @Transactional
    public void updateBalance(Long id, java.math.BigDecimal newBalance) {
        Center center = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(CENTER_RESOURCE, id));
        center.setAmount(newBalance);
        repository.save(center);
        log.info("Center#{} balance updated to {}", id, newBalance);
    }

    @Transactional
    public CenterResponse assignManager(Long centerId, Long managerId) {
        Center center = repository.findById(centerId)
                .orElseThrow(() -> new ResourceNotFoundException(CENTER_RESOURCE, centerId));
        center.setManagerId(managerId);
        return mapper.fromCenter(repository.save(center));
    }

    /**
     * Check if the current user can access a specific center.
     * - SUPER_ADMIN: can access all centers
     * - ADMIN: can only access centers they created
     * - Others: can only access their assigned centers
     */
    private boolean canAccessCenter(SecurityContext context, Center center) {
        if (context == null) {
            return false;
        }

        // SUPER_ADMIN and REGISSEUR can access all centers
        if (context.hasRole("SUPER_ADMIN") || context.hasRole("REGISSEUR")) {
            return true;
        }

        // ADMIN can only access centers they created
        if (context.hasRole("ADMIN")) {
            String currentUsername = context.getUsername();
            return currentUsername != null && currentUsername.equals(center.getCreatedBy());
        }

        // Others check accessible centers
        Set<Long> accessibleCenterIds = context.getAccessibleCenterIds();
        return accessibleCenterIds != null && accessibleCenterIds.contains(center.getId());
    }
}
