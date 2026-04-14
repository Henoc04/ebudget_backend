package com.expertise.ebudget.center.service;

import com.expertise.ebudget.center.client.UserServiceClient;
import com.expertise.ebudget.center.entity.Region;
import com.expertise.ebudget.center.entity.RegionRequest;
import com.expertise.ebudget.center.entity.RegionResponse;
import com.expertise.ebudget.center.exception.BadRequestException;
import com.expertise.ebudget.center.exception.ResourceNotFoundException;
import com.expertise.ebudget.center.mapper.RegionMapper;
import com.expertise.ebudget.center.repository.RegionRepository;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
public class RegionService {

    private static final Logger log = LoggerFactory.getLogger(RegionService.class);

    private final RegionRepository repository;
    private final RegionMapper mapper;
    private final UserServiceClient userServiceClient;

    @Transactional
    public Long createRegion(@Valid RegionRequest request) {
        log.info("Creating region: {}", request.code());
        if (repository.existsByCode(request.code().toUpperCase())) {
            throw new BadRequestException("Une région avec le code '" + request.code() + "' existe déjà.");
        }
        Region saved = repository.save(mapper.toRegion(request));
        if (saved.getManagerId() != null) {
            userServiceClient.assignRegion(saved.getManagerId(), saved.getId());
        }
        log.info("Region created with ID: {}", saved.getId());
        return saved.getId();
    }

    public List<RegionResponse> getAllRegions() {
        return repository.findAll().stream()
                .map(mapper::fromRegion)
                .toList();
    }

    public RegionResponse getRegionById(Long id) {
        return mapper.fromRegion(findOrThrow(id));
    }

    @Transactional
    public RegionResponse updateRegion(Long id, @Valid RegionRequest request) {
        log.info("Updating region ID: {}", id);
        Region region = findOrThrow(id);

        String newCode = request.code().toUpperCase();
        if (!newCode.equals(region.getCode()) && repository.existsByCodeAndIdNot(newCode, id)) {
            throw new BadRequestException("Une région avec le code '" + newCode + "' existe déjà.");
        }

        Long previousManagerId = region.getManagerId();
        region.setName(request.name());
        region.setCode(newCode);
        region.setManagerId(request.managerId());
        region.setType(request.type());
        Region saved = repository.save(region);

        // Sync region assignment on users when manager changes
        if (previousManagerId != null && !previousManagerId.equals(request.managerId())) {
            userServiceClient.unassignRegion(previousManagerId);
        }
        if (request.managerId() != null && !request.managerId().equals(previousManagerId)) {
            userServiceClient.assignRegion(request.managerId(), saved.getId());
        }

        return mapper.fromRegion(saved);
    }

    @Transactional
    public RegionResponse assignManager(Long id, Long managerId) {
        log.info("Assigning manager {} to region ID: {}", managerId, id);
        Region region = findOrThrow(id);
        region.setManagerId(managerId);
        return mapper.fromRegion(repository.save(region));
    }

    @Transactional
    public void deleteRegion(Long id) {
        log.info("Deleting region ID: {}", id);
        Region region = findOrThrow(id);
        if (region.getManagerId() != null) {
            userServiceClient.unassignRegion(region.getManagerId());
        }
        repository.deleteById(id);
    }

    private Region findOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Région", id));
    }
}