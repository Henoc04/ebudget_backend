package com.expertise.ebudget.budget.entity.budget;

public enum BudgetStatus {
    /** Budget en cours de rédaction par le chef de centre */
    DRAFT,
    /** Soumis au directeur de district pour première révision */
    SUBMITTED,
    /** Corrections demandées par le directeur */
    CORRECTION_REQUESTED,
    /** Corrections apportées par le chef de centre, en attente de re-validation */
    CORRECTED,
    /** Autorisé à la signature par le régisseur */
    AUTHORIZED,
    /** Approuvé par le directeur de district, en attente de validation finale */
    PENDING_FINAL_VALIDATION,
    /** Validé définitivement */
    VALIDATED,
    // Legacy states — kept for backward compatibility
    APPROVED,
    REJECTED
}