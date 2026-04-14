package com.expertise.ebudget.budget.controller;

import com.expertise.ebudget.budget.entity.budget.Budget;
import com.expertise.ebudget.budget.entity.budget.BudgetRequest;
import com.expertise.ebudget.budget.entity.center.CenterClient;
import com.expertise.ebudget.budget.entity.center.CenterResponse;
import com.expertise.ebudget.budget.repository.BudgetRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
class BudgetControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17")
            .withDatabaseName("budget_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.flyway.enabled", () -> "false");
        registry.add("eureka.client.enabled", () -> "false");
        registry.add("spring.cloud.config.enabled", () -> "false");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BudgetRepository budgetRepository;

    @MockBean
    private CenterClient centerClient;

    private CenterResponse centerResponse;

    @BeforeEach
    void setUp() {
        budgetRepository.deleteAll();
        centerResponse = new CenterResponse(1L, "Test Center", "Test Location", "Test Manager", BigDecimal.ZERO, "FR7612345678901234567890123");
    }

    @Test
    @DisplayName("Should create budget via REST API")
    void shouldCreateBudgetViaRestApi() throws Exception {
        when(centerClient.findById(1L)).thenReturn(Optional.of(centerResponse));

        BudgetRequest request = new BudgetRequest(null, 2024, "Integration Test Budget", 1L, null, null);

        mockMvc.perform(post("/api/v1/budgets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    @DisplayName("Should get all budgets via REST API")
    void shouldGetAllBudgetsViaRestApi() throws Exception {
        Budget budget = Budget.builder()
                .year(2024)
                .centerId(1L)
                .description("Test Budget")
                .build();
        budgetRepository.save(budget);

        mockMvc.perform(get("/api/v1/budgets"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("Should get budget by ID via REST API")
    void shouldGetBudgetByIdViaRestApi() throws Exception {
        Budget budget = Budget.builder()
                .year(2024)
                .centerId(1L)
                .description("Test Budget")
                .build();
        budget = budgetRepository.save(budget);

        mockMvc.perform(get("/api/v1/budgets/{id}", budget.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.year").value(2024))
                .andExpect(jsonPath("$.description").value("Test Budget"));
    }

    @Test
    @DisplayName("Should return 404 when budget not found")
    void shouldReturn404WhenBudgetNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/budgets/{id}", 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should delete budget via REST API")
    void shouldDeleteBudgetViaRestApi() throws Exception {
        Budget budget = Budget.builder()
                .year(2024)
                .centerId(1L)
                .description("Test Budget")
                .build();
        budget = budgetRepository.save(budget);

        mockMvc.perform(delete("/api/v1/budgets/{id}", budget.getId()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/budgets/{id}", budget.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should get budgets by year via REST API")
    void shouldGetBudgetsByYearViaRestApi() throws Exception {
        Budget budget = Budget.builder()
                .year(2024)
                .centerId(1L)
                .description("Test Budget 2024")
                .build();
        budgetRepository.save(budget);

        mockMvc.perform(get("/api/v1/budgets/year/{year}", 2024))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)));
    }
}
