package com.expertise.ebudget.budget.entity.budget;

import com.expertise.ebudget.budget.entity.activity.Activity;
import com.expertise.ebudget.budget.entity.budgetFunding.BudgetFunding;
import com.expertise.ebudget.budget.entity.history.BudgetHistory;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import com.expertise.ebudget.common.security.entity.TenantAwareEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@SuperBuilder
@Entity
@Table(indexes = {
    @Index(name = "idx_budget_center_id", columnList = "center_id"),
    @Index(name = "idx_budget_year",      columnList = "year"),
    @Index(name = "idx_budget_status",    columnList = "status")
})
// Suppress the inherited TenantEntityListener — center_id is updatable=false so the
// @PreUpdate tenant-match check would incorrectly block REGISSEUR (multi-center users).
// @PrePersist auto-assignment is replicated below.
@ExcludeSuperclassListeners
public class Budget extends TenantAwareEntity {

    /**
     * Auto-assign centerId from the security context when a new budget is persisted.
     * Replaces the @PrePersist from TenantEntityListener (excluded above).
     */
    @PrePersist
    protected void onBudgetPrePersist() {
        if (getCenterId() == null) {
            Long tenantId = SecurityContextHolder.getCurrentTenantId();
            if (tenantId != null) {
                setCenterId(tenantId);
                log.debug("Auto-assigned tenant {} to new Budget", tenantId);
            } else {
                log.warn("No tenant context found when persisting Budget");
            }
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Integer year;
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private BudgetStatus status = BudgetStatus.DRAFT;

    @Version
    private Integer version;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "validated_at")
    private LocalDateTime validatedAt;

    @Column(name = "validated_by")
    private String validatedBy;

    @Column(name = "signed_document_path", length = 500)
    private String signedDocumentPath;

    @Column(name = "signed_document_name")
    private String signedDocumentName;

    @Column(name = "signed_document_uploaded_at")
    private LocalDateTime signedDocumentUploadedAt;

    @Column(name = "signed_document_uploaded_by")
    private String signedDocumentUploadedBy;

    @Column(name = "correction_comment", columnDefinition = "TEXT")
    private String correctionComment;

    @Column(name = "correction_requested_by")
    private String correctionRequestedBy;

    @Column(name = "correction_requested_at")
    private LocalDateTime correctionRequestedAt;

    @OneToMany(mappedBy = "budget")
    private List<Activity> activities;

    @OneToMany(mappedBy = "budget")
    private List<BudgetFunding> financingOfBudgets;

    @OneToMany(mappedBy = "budget", cascade = CascadeType.ALL)
    private List<BudgetHistory> historyEntries;

}
