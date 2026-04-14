package com.expertise.ebudget.center.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
@Entity
public class Center {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String location;
    private String manager;
    private BigDecimal amount;
    private String iban;

    @CreationTimestamp
    private LocalDateTime addDate;

    @Column(name = "created_by", updatable = false)
    private String createdBy;

    // ── Champs hiérarchie régionale ──────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private StructureType type = StructureType.CENTRE;

    /** ID du gestionnaire assigné (référence externe vers user-service) */
    @Column(name = "manager_id")
    private Long managerId;
}