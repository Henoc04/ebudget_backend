package com.expertise.ebudget.budget.entity.recipe;

import com.expertise.ebudget.budget.entity.budgetFunding.BudgetFunding;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
@Entity
public class Recipe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    /** Plafond FBP (montant maximum de la période) */
    private BigDecimal plafond;

    /** Score de performance obtenu (0–100) */
    @Column(name = "score_percentage")
    private BigDecimal scorePercentage;

    /** Montant calculé = plafond × score / 100 */
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private RecipeStatus status;

    // ── Validation STAS ─────────────────────────────────────────────
    @Column(name = "submitted_at_stas")
    private LocalDateTime submittedAtStas;

    @Column(name = "validated_at_stas")
    private LocalDateTime validatedAtStas;

    @Column(name = "validated_by_stas")
    private String validatedByStas;

    // ── Validation Chef de centre ────────────────────────────────────
    @Column(name = "submitted_at_chef")
    private LocalDateTime submittedAtChef;

    @Column(name = "validated_at_chef")
    private LocalDateTime validatedAtChef;

    @Column(name = "validated_by_chef")
    private String validatedByChef;

    // ── Notification Régisseur / Paiement ────────────────────────────
    @Column(name = "notified_at")
    private LocalDateTime notifiedAt;

    @Column(name = "payment_date")
    private LocalDateTime paymentDate;

    /** Note renseignée par le gestionnaire lors de la soumission à la STAS */
    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

    @ManyToOne
    @JoinColumn(name = "budgetFunding_id")
    private BudgetFunding budgetFunding;
}
