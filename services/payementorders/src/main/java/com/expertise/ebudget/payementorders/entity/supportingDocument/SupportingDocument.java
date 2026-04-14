package com.expertise.ebudget.payementorders.entity.supportingDocument;

import com.expertise.ebudget.payementorders.entity.order.PaymentOrder;
import jakarta.persistence.*;
import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
@Entity
@Table(name = "supporting_document")
public class SupportingDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String filename;

    @Column(name = "file_type")
    private String fileType;

    @Column(name = "storage_path")
    private String storagePath;

    @Column(name = "file_size")
    private String fileSize;

    @Column(name = "upload_date")
    private String uploadDate;

    @Column(name = "base64_data")
    private String base64Data;

    @ManyToOne
    @JoinColumn(name = "payment_order_id")
    private PaymentOrder paymentOrder;
}
