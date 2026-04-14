package com.expertise.ebudget.budget.repository;

import com.expertise.ebudget.budget.entity.history.BudgetActionType;
import com.expertise.ebudget.budget.entity.history.BudgetHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BudgetHistoryRepository extends JpaRepository<BudgetHistory, Long> {

    List<BudgetHistory> findByBudgetIdOrderByModifiedAtDesc(Long budgetId);

    Page<BudgetHistory> findByBudgetIdOrderByModifiedAtDesc(Long budgetId, Pageable pageable);

    Optional<BudgetHistory> findByBudgetIdAndVersion(Long budgetId, Integer version);

    @Query("SELECT bh FROM BudgetHistory bh WHERE bh.budget.id = :budgetId AND bh.version IN (:version1, :version2) ORDER BY bh.version ASC")
    List<BudgetHistory> findByBudgetIdAndVersions(@Param("budgetId") Long budgetId,
                                                   @Param("version1") Integer version1,
                                                   @Param("version2") Integer version2);

    @Query("SELECT COALESCE(MAX(bh.version), 0) FROM BudgetHistory bh WHERE bh.budget.id = :budgetId")
    Integer findMaxVersionByBudgetId(@Param("budgetId") Long budgetId);

    List<BudgetHistory> findByBudgetYearOrderByModifiedAtDesc(Integer budgetYear);

    List<BudgetHistory> findByCenterIdOrderByModifiedAtDesc(Long centerId);

    List<BudgetHistory> findByActionTypeOrderByModifiedAtDesc(BudgetActionType actionType);

    @Query("SELECT bh FROM BudgetHistory bh WHERE bh.budget.id = :budgetId AND bh.modifiedAt BETWEEN :startDate AND :endDate ORDER BY bh.modifiedAt DESC")
    List<BudgetHistory> findByBudgetIdAndDateRange(@Param("budgetId") Long budgetId,
                                                    @Param("startDate") LocalDateTime startDate,
                                                    @Param("endDate") LocalDateTime endDate);

    @Query("SELECT bh FROM BudgetHistory bh WHERE bh.modifiedBy = :username ORDER BY bh.modifiedAt DESC")
    List<BudgetHistory> findByModifiedBy(@Param("username") String username);

    long countByBudgetId(Long budgetId);
}
