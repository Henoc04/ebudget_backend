package com.expertise.ebudget.payementorders.entity.wiretransfer;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record WireTransferResponse(
        Long id,
        Long budgetId,
        Long centerId,
        String reference,
        BigDecimal amount,
        String recipientName,
        String recipientAccount,
        String recipientBank,
        String description,
        LocalDateTime date,
        WireTransferStatus status,
        String createdBy,
        String approvedBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
