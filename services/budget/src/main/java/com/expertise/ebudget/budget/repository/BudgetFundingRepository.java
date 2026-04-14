package com.expertise.ebudget.budget.repository;

import com.expertise.ebudget.budget.entity.budgetFunding.BudgetFunding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface BudgetFundingRepository extends JpaRepository<BudgetFunding, Long> {

    List<BudgetFunding> findBudgetFundingsByBudgetId(Long budgetId);

    @Query("SELECT bf FROM BudgetFunding bf JOIN FETCH bf.budget b LEFT JOIN FETCH b.activities JOIN FETCH bf.financing WHERE b.id = :budgetId AND bf.financing.id = :financingId")
    BudgetFunding findBudgetFundingByBudgetIdAndFinancingId(Long budgetId, Long financingId);
}
