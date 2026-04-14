package com.expertise.ebudget.payementorders.entity.order;

import com.expertise.ebudget.payementorders.entity.supplier.Supplier;
import com.expertise.ebudget.payementorders.entity.supportingDocument.SupportingDocument;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
@Entity
public class PaymentOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String orderNumber;
    private String paymentMethod;
    private BigDecimal amount;
    private Integer lineCode;
    private String status;
    private String correctionComment;
    private String description;
    private Long budgetId;
    private Long centerId;
    private String typeDepense;

    private Date date;

    @ElementCollection
    private List<Long> listSubActivitiesIds;

    @ManyToOne
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @OneToMany(mappedBy = "paymentOrder", cascade = CascadeType.ALL)
    private List<SupportingDocument> supportingDocuments;

}
