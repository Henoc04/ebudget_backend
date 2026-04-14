package com.expertise.ebudget.budget.entity.subActivity;

import com.expertise.ebudget.budget.entity.activity.Activity;
import com.expertise.ebudget.budget.entity.financing.Financing;
import com.expertise.ebudget.budget.entity.nomenclature.Nomenclature;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Builder
@Entity
@Table(indexes = {
    @Index(name = "idx_subactivity_activity_id",     columnList = "activity_id"),
    @Index(name = "idx_subactivity_nomenclature_id", columnList = "nomenclature_id"),
    @Index(name = "idx_subactivity_financing_id",    columnList = "financing_id")
})
public class SubActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private Integer quantity;
    private Integer frequency;
    private BigDecimal unitCost;
    private Integer paidFrequency;
    private Integer quantityPaid;
    private BigDecimal actualUnitCost;

    @ManyToOne
    @JoinColumn(name = "activity_id")
    private Activity activity;

    @ManyToOne
    @JoinColumn(name = "nomenclature_id")
    private Nomenclature nomenclature;

    @ManyToOne
    @JoinColumn(name = "financing_id")
    private Financing financing;

}
