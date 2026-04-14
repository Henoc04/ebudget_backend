package com.expertise.ebudget.budget.entity.history;

import com.expertise.ebudget.budget.entity.budget.Budget;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
@Entity
@Table(name = "budget_history", indexes = {
        @Index(name = "idx_budget_history_budget_id", columnList = "budget_id"),
        @Index(name = "idx_budget_history_budget_year", columnList = "budgetYear"),
        @Index(name = "idx_budget_history_center_id", columnList = "centerId"),
        @Index(name = "idx_budget_history_modified_at", columnList = "modifiedAt")
})
public class BudgetHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "budget_id", nullable = false)
    private Budget budget;

    @Column(nullable = false)
    private Integer budgetYear;

    @Column(nullable = false)
    private Long centerId;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String snapshotJson;

    @Column(nullable = false)
    private LocalDateTime modifiedAt;

    @Column(nullable = false)
    private String modifiedBy;

    private String modifiedByUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BudgetActionType actionType;

    @Column(length = 1000)
    private String businessComment;

    @Column(nullable = false)
    private Integer version;
}
