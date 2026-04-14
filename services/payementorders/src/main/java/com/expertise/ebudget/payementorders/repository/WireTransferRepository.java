package com.expertise.ebudget.payementorders.repository;

import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransfer;
import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface WireTransferRepository extends JpaRepository<WireTransfer, Long> {

    List<WireTransfer> findByBudgetId(Long budgetId);

    List<WireTransfer> findByCenterId(Long centerId);

    boolean existsByReference(String reference);

    List<WireTransfer> findByCenterIdAndStatusIn(Long centerId, List<WireTransferStatus> statuses);

    @Query("SELECT COALESCE(SUM(w.amount), 0) FROM WireTransfer w WHERE w.centerId = :centerId AND w.status IN :statuses")
    BigDecimal sumAmountByCenterIdAndStatusIn(@Param("centerId") Long centerId, @Param("statuses") List<WireTransferStatus> statuses);
}
