package com.expertise.ebudget.payementorders.entity.order;


import com.expertise.ebudget.payementorders.entity.budget.SubActivityResponse;
import com.expertise.ebudget.payementorders.entity.supportingDocument.SupportingDocumentResponse;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

public record PaymentOrderResponse(
        Long id,
        String orderNumber,
        String paymentMethod,
        BigDecimal amount,
        Date date,
        Long budgetId,
        Long centerId,
        String typeDepense,
        Integer lineCode,
        String status,
        String correctionComment,
        String description,
        List<SubActivityResponse> listSubActivities,
        Long supplierId,
        List<SupportingDocumentResponse> supportingDocuments
) {
}
