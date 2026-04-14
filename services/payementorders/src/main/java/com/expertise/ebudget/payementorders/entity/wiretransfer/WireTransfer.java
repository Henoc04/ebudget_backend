package com.expertise.ebudget.payementorders.entity.wiretransfer;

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
@Table(name = "wire_transfer")
public class WireTransfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long budgetId;

    private Long centerId;

    @Column(unique = true)
    private String reference;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private String recipientName;

    @Column(nullable = false)
    private String recipientAccount;

    @Column(nullable = false)
    private String recipientBank;

    @Column(columnDefinition = "TEXT")
    private String description;

    private LocalDateTime date;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WireTransferStatus status;

    private String createdBy;

    private String approvedBy;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
