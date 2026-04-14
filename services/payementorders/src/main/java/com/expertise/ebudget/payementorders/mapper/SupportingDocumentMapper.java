package com.expertise.ebudget.payementorders.mapper;

import com.expertise.ebudget.payementorders.entity.supportingDocument.SupportingDocument;
import com.expertise.ebudget.payementorders.entity.supportingDocument.SupportingDocumentResponse;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@AllArgsConstructor
@Service
public class SupportingDocumentMapper {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public SupportingDocument toSupportingDocument(String filename, MultipartFile file, Path filePath) {
        return SupportingDocument.builder()
                .filename(filename)
                .fileType(file.getContentType())
                .storagePath(filePath.toString())
                .fileSize(formatFileSize(file.getSize()))
                .uploadDate(LocalDateTime.now().format(DATE_FORMATTER))
                .build();
    }

    public SupportingDocumentResponse fromSupportingDocument(SupportingDocument document) {
        return new SupportingDocumentResponse(
                document.getId(),
                document.getFilename(),
                document.getFileType(),
                document.getStoragePath(),
                document.getFileSize(),
                document.getUploadDate()
        );
    }

    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format("%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }
}
