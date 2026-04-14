package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.exception.BadRequestException;
import com.expertise.ebudget.budget.exception.ResourceNotFoundException;
import com.expertise.ebudget.budget.repository.BudgetRepository;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Service
public class BudgetDocumentService {

    private static final Logger log = LoggerFactory.getLogger(BudgetDocumentService.class);

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024; // 10 MB
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "application/pdf",
            "image/jpeg",
            "image/png",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private final BudgetRepository budgetRepository;
    private final Path uploadRoot;

    public BudgetDocumentService(
            BudgetRepository budgetRepository,
            @Value("${application.upload.path:uploads}") String uploadPath) {
        this.budgetRepository = budgetRepository;
        this.uploadRoot = Paths.get(uploadPath);
    }

    @Transactional
    public void uploadSignedDocument(Long budgetId, MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new BadRequestException("Le fichier est vide");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BadRequestException("Le fichier dépasse la taille maximale autorisée (10 Mo)");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new BadRequestException("Type de fichier non autorisé. Types acceptés : PDF, images, Word");
        }

        var budget = budgetRepository.findById(budgetId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget", budgetId));

        Path budgetDir = uploadRoot.resolve("budget/" + budgetId);
        if (!Files.exists(budgetDir)) {
            Files.createDirectories(budgetDir);
        }

        String originalName = file.getOriginalFilename() != null
                ? Paths.get(file.getOriginalFilename()).getFileName().toString()
                : "document";
        String storedName = UUID.randomUUID() + "_" + originalName;
        Path filePath = budgetDir.resolve(storedName);

        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        var ctx = SecurityContextHolder.getContext();
        String uploadedBy = ctx != null ? ctx.getUsername() : "system";

        budget.setSignedDocumentPath(filePath.toString());
        budget.setSignedDocumentName(originalName);
        budget.setSignedDocumentUploadedAt(LocalDateTime.now());
        budget.setSignedDocumentUploadedBy(uploadedBy);
        budgetRepository.save(budget);

        log.info("Document signé téléchargé pour le budget#{} par {}", budgetId, uploadedBy);
    }

    public Resource downloadSignedDocument(Long budgetId) throws MalformedURLException {
        var budget = budgetRepository.findById(budgetId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget", budgetId));

        if (budget.getSignedDocumentPath() == null) {
            throw new ResourceNotFoundException("Aucun document signé pour le budget " + budgetId);
        }

        Path filePath = Paths.get(budget.getSignedDocumentPath());
        Resource resource = new UrlResource(filePath.toUri());

        if (resource.exists() && resource.isReadable()) {
            return resource;
        }
        throw new ResourceNotFoundException("Fichier introuvable : " + budget.getSignedDocumentName());
    }
}
