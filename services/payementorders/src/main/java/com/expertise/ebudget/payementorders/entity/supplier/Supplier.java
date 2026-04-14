package com.expertise.ebudget.payementorders.entity.supplier;

import com.expertise.ebudget.common.security.entity.TenantAwareEntity;
import com.expertise.ebudget.payementorders.entity.order.PaymentOrder;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@SuperBuilder
@Entity
public class Supplier extends TenantAwareEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String firstName;
    private String lastName;
    private String taxpayerAccount;
    private String company;
    private String iban;

    @OneToMany(mappedBy = "supplier")
    List<PaymentOrder> orders;
}
