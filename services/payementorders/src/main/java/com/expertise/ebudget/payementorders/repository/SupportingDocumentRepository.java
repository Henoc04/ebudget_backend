package com.expertise.ebudget.payementorders.repository;

import com.expertise.ebudget.payementorders.entity.supportingDocument.SupportingDocument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupportingDocumentRepository extends JpaRepository<SupportingDocument, Long> {
}
