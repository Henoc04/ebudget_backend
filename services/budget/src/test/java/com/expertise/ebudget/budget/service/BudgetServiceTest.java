package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.budget.Budget;
import com.expertise.ebudget.budget.entity.budget.BudgetRequest;
import com.expertise.ebudget.budget.entity.budget.BudgetResponse;
import com.expertise.ebudget.budget.entity.center.CenterClient;
import com.expertise.ebudget.budget.entity.center.CenterResponse;
import com.expertise.ebudget.budget.exception.ResourceNotFoundException;
import com.expertise.ebudget.budget.mapper.ActivityMapper;
import com.expertise.ebudget.budget.mapper.BudgetMapper;
import com.expertise.ebudget.budget.repository.ActivityRepository;
import com.expertise.ebudget.budget.repository.BudgetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

    @Mock
    private BudgetRepository repository;

    @Mock
    private ActivityRepository activityRepository;

    @Mock
    private CenterClient centerClient;

    @Mock
    private BudgetMapper mapper;

    @Mock
    private ActivityMapper activityMapper;

    @InjectMocks
    private BudgetService budgetService;

    private Budget budget;
    private BudgetRequest budgetRequest;
    private BudgetResponse budgetResponse;
    private CenterResponse centerResponse;

    @BeforeEach
    void setUp() {
        budget = Budget.builder()
                .id(1L)
                .year(2024)
                .centerId(1L)
                .description("Test Budget")
                .build();

        budgetRequest = new BudgetRequest(1L, 2024, "Test Budget", 1L, null, null);

        budgetResponse = new BudgetResponse(1L, 2024, "Test Budget", 1L, null, null, null, null, null, null, null, null, null, null, null);

        centerResponse = new CenterResponse(1L, "Test Center", "Test Location", "Test Manager", BigDecimal.ZERO, "FR7612345678901234567890123");
    }

    @Test
    @DisplayName("Should create budget successfully")
    void shouldCreateBudgetSuccessfully() {
        when(centerClient.findById(1L)).thenReturn(Optional.of(centerResponse));
        when(mapper.toBudget(budgetRequest)).thenReturn(budget);
        when(repository.save(any(Budget.class))).thenReturn(budget);

        Long result = budgetService.createBudget(budgetRequest);

        assertThat(result).isEqualTo(1L);
        verify(centerClient).findById(1L);
        verify(repository).save(any(Budget.class));
    }

    @Test
    @DisplayName("Should throw exception when center not found")
    void shouldThrowExceptionWhenCenterNotFound() {
        when(centerClient.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetService.createBudget(budgetRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Center not found with ID: 1");

        verify(repository, never()).save(any(Budget.class));
    }

    @Test
    @DisplayName("Should get all budgets")
    void shouldGetAllBudgets() {
        List<Budget> budgets = Arrays.asList(budget);
        when(repository.findAll()).thenReturn(budgets);
        when(mapper.fromBudget(budget)).thenReturn(budgetResponse);

        List<BudgetResponse> result = budgetService.getAllBudgets();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(1L);
        verify(repository).findAll();
    }

    @Test
    @DisplayName("Should get budget by ID")
    void shouldGetBudgetById() {
        when(repository.findById(1L)).thenReturn(Optional.of(budget));
        when(mapper.fromBudget(budget)).thenReturn(budgetResponse);

        BudgetResponse result = budgetService.getBudgetById(1L);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(1L);
        verify(repository).findById(1L);
    }

    @Test
    @DisplayName("Should throw exception when budget not found by ID")
    void shouldThrowExceptionWhenBudgetNotFoundById() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetService.getBudgetById(1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Budget not found with ID: 1");
    }

    @Test
    @DisplayName("Should update budget successfully")
    void shouldUpdateBudgetSuccessfully() {
        when(repository.findById(1L)).thenReturn(Optional.of(budget));
        when(repository.save(any(Budget.class))).thenReturn(budget);
        when(mapper.fromBudget(budget)).thenReturn(budgetResponse);

        BudgetResponse result = budgetService.updateBudget(budgetRequest);

        assertThat(result).isNotNull();
        verify(repository).findById(1L);
        verify(repository).save(any(Budget.class));
    }

    @Test
    @DisplayName("Should delete budget successfully")
    void shouldDeleteBudgetSuccessfully() {
        when(repository.findById(1L)).thenReturn(Optional.of(budget));
        doNothing().when(repository).deleteById(1L);

        budgetService.deleteBudgetById(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    @DisplayName("Should get budgets by center ID")
    void shouldGetBudgetsByCenterId() {
        List<Budget> budgets = Arrays.asList(budget);
        when(repository.findBudgetsByCenterId(1L)).thenReturn(budgets);
        when(mapper.fromBudget(budget)).thenReturn(budgetResponse);

        List<BudgetResponse> result = budgetService.getBudgetByCenterId(1L);

        assertThat(result).hasSize(1);
        verify(repository).findBudgetsByCenterId(1L);
    }

    @Test
    @DisplayName("Should get budgets by year")
    void shouldGetBudgetsByYear() {
        List<Budget> budgets = Arrays.asList(budget);
        when(repository.findBudgetsByYear(2024)).thenReturn(budgets);
        when(mapper.fromBudget(budget)).thenReturn(budgetResponse);

        List<BudgetResponse> result = budgetService.getBudgetByYear(2024);

        assertThat(result).hasSize(1);
        verify(repository).findBudgetsByYear(2024);
    }
}
