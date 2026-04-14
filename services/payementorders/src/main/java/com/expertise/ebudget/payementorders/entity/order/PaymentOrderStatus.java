package com.expertise.ebudget.payementorders.entity.order;

import java.util.Map;
import java.util.Set;

public enum PaymentOrderStatus {
    DRAFT,
    SUBMITTED,
    PENDING,
    CORRECTION_REQUESTED,
    FOR_SIGNATURE,
    APPROVED,
    REJECTED,
    PAID,
    COMPLETED,
    CANCELLED,
    // Workflow FBP (source de financement Fonds Budgétaire Propre)
    NOTE_REQUESTED,
    STAS_VALIDATION,
    PROVISIONAL_INVOICE,
    FBP_VALIDATED;

    private static final Map<PaymentOrderStatus, Set<PaymentOrderStatus>> VALID_TRANSITIONS = Map.ofEntries(
            Map.entry(DRAFT,               Set.of(PENDING, SUBMITTED, CANCELLED)),
            Map.entry(SUBMITTED,           Set.of(PENDING, APPROVED, REJECTED, CORRECTION_REQUESTED, FOR_SIGNATURE, DRAFT)),
            // PENDING est le point de départ commun : vers workflow standard OU workflow FBP
            Map.entry(PENDING,             Set.of(CORRECTION_REQUESTED, FOR_SIGNATURE, APPROVED, DRAFT, NOTE_REQUESTED)),
            Map.entry(CORRECTION_REQUESTED,Set.of(PENDING, DRAFT)),
            Map.entry(FOR_SIGNATURE,       Set.of(APPROVED, CORRECTION_REQUESTED)),
            Map.entry(APPROVED,            Set.of(PAID, COMPLETED, CANCELLED)),
            Map.entry(REJECTED,            Set.of(DRAFT)),
            Map.entry(PAID,                Set.of()),
            Map.entry(COMPLETED,           Set.of()),
            Map.entry(CANCELLED,           Set.of()),
            // Transitions FBP
            Map.entry(NOTE_REQUESTED,      Set.of(STAS_VALIDATION, CORRECTION_REQUESTED)),
            Map.entry(STAS_VALIDATION,     Set.of(PROVISIONAL_INVOICE, CORRECTION_REQUESTED)),
            Map.entry(PROVISIONAL_INVOICE, Set.of(FBP_VALIDATED, CORRECTION_REQUESTED)),
            Map.entry(FBP_VALIDATED,       Set.of())
    );

    public boolean canTransitionTo(PaymentOrderStatus next) {
        return VALID_TRANSITIONS.getOrDefault(this, Set.of()).contains(next);
    }
}
