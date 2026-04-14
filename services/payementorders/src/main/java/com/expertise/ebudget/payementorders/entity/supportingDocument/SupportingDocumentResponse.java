package com.expertise.ebudget.payementorders.entity.supportingDocument;

public record SupportingDocumentResponse(
        Long id,
        String filename,
        String fileType,
        String storagePath,
        String fileSize,
        String uploadDate
) {
}
