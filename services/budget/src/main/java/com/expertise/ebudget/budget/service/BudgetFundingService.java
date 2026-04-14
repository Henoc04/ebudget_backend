package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.budget.Budget;
import com.expertise.ebudget.budget.entity.budgetFunding.BudgetFunding;
import com.expertise.ebudget.budget.entity.budgetFunding.BudgetFundingRequest;
import com.expertise.ebudget.budget.entity.budgetFunding.BudgetFundingResponse;
import com.expertise.ebudget.budget.entity.financing.Financing;
import com.expertise.ebudget.budget.exception.ResourceNotFoundException;
import com.expertise.ebudget.budget.mapper.BudgetFundingMapper;
import com.expertise.ebudget.budget.repository.BudgetFundingRepository;
import com.expertise.ebudget.budget.repository.BudgetRepository;
import com.expertise.ebudget.budget.repository.FinancingRepository;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
public class BudgetFundingService {

    private static final Logger log = LoggerFactory.getLogger(BudgetFundingService.class);

    private final BudgetFundingRepository repository;
    private final BudgetRepository budgetRepository;
    private final FinancingRepository financingRepository;
    private final BudgetFundingMapper mapper;

    @Transactional
    public Long createBudgetFunding(@Valid BudgetFundingRequest request) {
        log.info("Creating budget funding for budget ID: {} and financing ID: {}", request.budgetId(), request.financingId());
        var budget = findBudgetById(request.budgetId());
        var financing = findFinancingById(request.financingId());

        Long budgetFundingId = repository.save(mapper.toBudgetFunding(request, budget, financing)).getId();
        log.info("Budget funding created with ID: {}", budgetFundingId);
        return budgetFundingId;
    }

    @Transactional(readOnly = true)
    public List<BudgetFundingResponse> getAllBudgetFundings() {
        log.debug("Fetching all budget fundings");
        return repository.findAll().stream()
                .map(mapper::fromBudgetFunding)
                .toList();
    }

    @Transactional(readOnly = true)
    public BudgetFundingResponse getBudgetFundingById(Long budgetFundingId) {
        log.debug("Fetching budget funding with ID: {}", budgetFundingId);
        var budgetFunding = findBudgetFundingById(budgetFundingId);
        return mapper.fromBudgetFunding(budgetFunding);
    }

    @Transactional(readOnly = true)
    public List<BudgetFundingResponse> getBudgetFundingsByBudgetId(Long budgetId) {
        log.debug("Fetching budget fundings for budget ID: {}", budgetId);
        findBudgetById(budgetId); // Validate budget exists
        return repository.findBudgetFundingsByBudgetId(budgetId).stream()
                .map(mapper::fromBudgetFunding)
                .toList();
    }

    @Transactional(readOnly = true)
    public BudgetFundingResponse getBudgetFundingsByBudgetIdAndFinancingId(Long budgetId, Long financingId) {
        log.debug("Fetching budget funding for budget ID: {} and financing ID: {}", budgetId, financingId);
        findBudgetById(budgetId); // Validate budget exists
        findFinancingById(financingId); // Validate financing exists

        var budgetFunding = repository.findBudgetFundingByBudgetIdAndFinancingId(budgetId, financingId);
        if (budgetFunding == null) {
            throw new ResourceNotFoundException("BudgetFunding", "budgetId=" + budgetId + ", financingId=" + financingId);
        }
        return mapper.fromBudgetFunding(budgetFunding);
    }

    @Transactional
    public BudgetFundingResponse updateBudgetFunding(@Valid BudgetFundingRequest request) {
        log.info("Updating budget funding with ID: {}", request.id());
        var budgetFunding = findBudgetFundingById(request.id());
        var financing = findFinancingById(request.financingId());

        budgetFunding.setFinancing(financing);
        budgetFunding.setAmount(request.amount());
        repository.save(budgetFunding);
        log.info("Budget funding updated successfully: {}", request.id());
        return mapper.fromBudgetFunding(budgetFunding);
    }

    @Transactional
    public void deleteBudgetFundingById(Long budgetFundingId) {
        log.info("Deleting budget funding with ID: {}", budgetFundingId);
        findBudgetFundingById(budgetFundingId);
        repository.deleteById(budgetFundingId);
        log.info("Budget funding deleted successfully: {}", budgetFundingId);
    }

    private BudgetFunding findBudgetFundingById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("BudgetFunding", id));
    }

    private Budget findBudgetById(Long id) {
        return budgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Budget", id));
    }

    private Financing findFinancingById(Long id) {
        return financingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Financing", id));
    }
}
