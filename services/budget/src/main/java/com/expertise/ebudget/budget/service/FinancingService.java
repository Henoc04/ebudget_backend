package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.financing.Financing;
import com.expertise.ebudget.budget.entity.financing.FinancingRequest;
import com.expertise.ebudget.budget.entity.financing.FinancingResponse;
import com.expertise.ebudget.budget.exception.ResourceNotFoundException;
import com.expertise.ebudget.budget.mapper.FinancingMapper;
import com.expertise.ebudget.budget.repository.FinancingRepository;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@AllArgsConstructor
@Service
public class FinancingService {

    private static final Logger log = LoggerFactory.getLogger(FinancingService.class);

    private final FinancingRepository repository;
    private final FinancingMapper mapper;

    @Transactional
    public Long createFinancing(@Valid FinancingRequest request) {
        log.info("Creating financing with name: {}", request.name());
        Long financingId = repository.save(mapper.toFinancing(request)).getId();
        log.info("Financing created with ID: {}", financingId);
        return financingId;
    }

    @Transactional(readOnly = true)
    public List<FinancingResponse> getAllFinancing() {
        log.debug("Fetching all financings");
        return repository.findAll().stream()
                .map(mapper::fromFinancing)
                .toList();
    }

    @Transactional(readOnly = true)
    public FinancingResponse getFinancingById(Long financingId) {
        log.debug("Fetching financing with ID: {}", financingId);
        var financing = findFinancingById(financingId);
        return mapper.fromFinancing(financing);
    }

    @Transactional
    public FinancingResponse updateFinancing(@Valid FinancingRequest request) {
        log.info("Updating financing with ID: {}", request.id());
        var financing = findFinancingById(request.id());

        financing.setName(request.name());
        financing.setDescription(request.description());
        repository.save(financing);
        log.info("Financing updated successfully: {}", request.id());
        return mapper.fromFinancing(financing);
    }

    @Transactional
    public void deleteFinancingById(Long financingId) {
        log.info("Deleting financing with ID: {}", financingId);
        var financing = findFinancingById(financingId);
        repository.deleteById(financing.getId());
        log.info("Financing deleted successfully: {}", financingId);
    }

    private Financing findFinancingById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Financing", id));
    }
}
