package com.expertise.ebudget.payementorders.repository;

import com.expertise.ebudget.payementorders.entity.order.PaymentOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, Long> {

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM PaymentOrder p WHERE p.budgetId = :budgetId")
    BigDecimal sumAmountByBudgetId(@Param("budgetId") Long budgetId);

    /**
     * Somme uniquement les ordres en attente (non encore approuvés/annulés/rejetés).
     * Utilisé pour la vérification du solde lors de la création d'un ordre,
     * afin d'éviter le double comptage avec les ordres déjà déduits du solde centre.
     */
    @Query("""
        SELECT COALESCE(SUM(p.amount), 0) FROM PaymentOrder p
        WHERE p.budgetId = :budgetId
          AND (p.status IS NULL OR p.status NOT IN (
            'APPROVED', 'FBP_VALIDATED', 'COMPLETED', 'PAID', 'REJECTED', 'CANCELLED'
          ))
        """)
    BigDecimal sumPendingAmountByBudgetId(@Param("budgetId") Long budgetId);

    List<PaymentOrder> findByBudgetId(Long budgetId);

    List<PaymentOrder> findByCenterId(Long centerId);
}
