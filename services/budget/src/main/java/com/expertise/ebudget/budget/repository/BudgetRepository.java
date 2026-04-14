package com.expertise.ebudget.budget.repository;

import com.expertise.ebudget.budget.entity.budget.Budget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    @Query("SELECT DISTINCT b FROM Budget b LEFT JOIN FETCH b.activities WHERE b.centerId = :centerId")
    List<Budget> findBudgetsByCenterId(@Param("centerId") Long centerId);

    @Query("SELECT DISTINCT b FROM Budget b LEFT JOIN FETCH b.activities WHERE b.year = :year")
    List<Budget> findBudgetsByYear(@Param("year") Integer year);

    @Query("SELECT DISTINCT b FROM Budget b LEFT JOIN FETCH b.activities WHERE b.id = :id")
    java.util.Optional<Budget> findByIdWithActivities(@Param("id") Long id); // NOSONAR - inline Optional is intentional
}
