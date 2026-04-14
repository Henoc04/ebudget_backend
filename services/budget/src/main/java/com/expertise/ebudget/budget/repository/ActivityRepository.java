package com.expertise.ebudget.budget.repository;

import com.expertise.ebudget.budget.entity.activity.Activity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    @Query("SELECT DISTINCT a FROM Activity a LEFT JOIN FETCH a.subActivities sa LEFT JOIN FETCH sa.nomenclature LEFT JOIN FETCH sa.financing WHERE a.budget.id = :budgetId")
    List<Activity> findByBudgetId(@Param("budgetId") Long budgetId);
}
