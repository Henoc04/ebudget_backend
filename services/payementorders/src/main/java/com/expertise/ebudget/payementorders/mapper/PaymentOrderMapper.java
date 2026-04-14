package com.expertise.ebudget.payementorders.mapper;

import com.expertise.ebudget.payementorders.entity.budget.BudgetClient;
import com.expertise.ebudget.payementorders.entity.budget.SubActivityResponse;
import com.expertise.ebudget.payementorders.entity.order.PaymentOrder;
import com.expertise.ebudget.payementorders.entity.order.PaymentOrderRequest;
import com.expertise.ebudget.payementorders.entity.order.PaymentOrderResponse;
import com.expertise.ebudget.payementorders.entity.supplier.Supplier;
import com.expertise.ebudget.payementorders.entity.supportingDocument.SupportingDocumentResponse;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Objects;


@Service
@AllArgsConstructor
public class PaymentOrderMapper {

    private final BudgetClient budgetClient;
    private final SupportingDocumentMapper supportingDocumentMapper;

    public PaymentOrder toPaymentOrder(@Valid Supplier supplier, PaymentOrderRequest request) {
        return PaymentOrder.builder()
                .orderNumber(request.orderNumber())
                .paymentMethod(request.paymentMethod())
                .amount(request.amount())
                .date(request.date())
                .budgetId(request.budgetId())
                .typeDepense(request.typeDepense())
                .lineCode(request.lineCode())
                .status(request.status())
                .description(request.description())
                .listSubActivitiesIds(request.listSubActivities().stream()
                        .map(SubActivityResponse::id)
                        .toList())
                .supplier(supplier)
                .build();
    }

    public PaymentOrderResponse fromPaymentOrder(PaymentOrder paymentOrder) {
        List<SubActivityResponse> subActivities = paymentOrder.getListSubActivitiesIds().stream()
                .map(id -> budgetClient.findSubActivityById(id).orElse(null))
                .filter(Objects::nonNull)
                .toList();

        List<SupportingDocumentResponse> documents = paymentOrder.getSupportingDocuments() != null
                ? paymentOrder.getSupportingDocuments().stream()
                    .map(supportingDocumentMapper::fromSupportingDocument)
                    .toList()
                : Collections.emptyList();

        return new PaymentOrderResponse(
                paymentOrder.getId(),
                paymentOrder.getOrderNumber(),
                paymentOrder.getPaymentMethod(),
                paymentOrder.getAmount(),
                paymentOrder.getDate(),
                paymentOrder.getBudgetId(),
                paymentOrder.getCenterId(),
                paymentOrder.getTypeDepense(),
                paymentOrder.getLineCode(),
                paymentOrder.getStatus(),
                paymentOrder.getCorrectionComment(),
                paymentOrder.getDescription(),
                subActivities,
                paymentOrder.getSupplier().getId(),
                documents
        );
    }
}
