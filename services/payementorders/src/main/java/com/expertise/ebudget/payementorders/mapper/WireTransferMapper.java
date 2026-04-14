package com.expertise.ebudget.payementorders.mapper;

import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransfer;
import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransferRequest;
import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransferResponse;
import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransferStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class WireTransferMapper {

    public WireTransfer toWireTransfer(WireTransferRequest request, String createdBy) {
        String reference = request.reference();
        if (reference == null || reference.isBlank()) {
            String shortUuid = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            reference = "WT-" + LocalDateTime.now().getYear() + "-" + shortUuid;
        }

        WireTransferStatus status = request.status() != null ? request.status() : WireTransferStatus.DRAFT;

        return WireTransfer.builder()
                .budgetId(request.budgetId())
                .reference(reference)
                .amount(request.amount())
                .recipientName(request.recipientName())
                .recipientAccount(request.recipientAccount())
                .recipientBank(request.recipientBank())
                .description(request.description())
                .date(request.date() != null ? request.date().atStartOfDay() : null)
                .status(status)
                .createdBy(createdBy)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    public WireTransferResponse fromWireTransfer(WireTransfer wt) {
        return new WireTransferResponse(
                wt.getId(),
                wt.getBudgetId(),
                wt.getCenterId(),
                wt.getReference(),
                wt.getAmount(),
                wt.getRecipientName(),
                wt.getRecipientAccount(),
                wt.getRecipientBank(),
                wt.getDescription(),
                wt.getDate(),
                wt.getStatus(),
                wt.getCreatedBy(),
                wt.getApprovedBy(),
                wt.getCreatedAt(),
                wt.getUpdatedAt()
        );
    }
}
