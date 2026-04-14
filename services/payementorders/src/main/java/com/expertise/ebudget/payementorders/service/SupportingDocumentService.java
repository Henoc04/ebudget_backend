package com.expertise.ebudget.payementorders.service;

import com.expertise.ebudget.payementorders.entity.supportingDocument.SupportingDocument;
import com.expertise.ebudget.payementorders.exception.ResourceNotFoundException;
import com.expertise.ebudget.payementorders.mapper.SupportingDocumentMapper;
import com.expertise.ebudget.payementorders.repository.PaymentOrderRepository;
import com.expertise.ebudget.payementorders.repository.SupportingDocumentRepository;
import com.expertise.ebudget.payementorders.exception.BadRequestException;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class SupportingDocumentService {

    private static final Logger log = LoggerFactory.getLogger(SupportingDocumentService.class);

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024; // 10 MB
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/jpeg",
            "image/png",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    );

    private final SupportingDocumentRepository supportingDocumentRepository;
    private final PaymentOrderRepository orderRepository;
    private final SupportingDocumentMapper mapper;
    private final Path root;

    public SupportingDocumentService(
            SupportingDocumentRepository supportingDocumentRepository,
            PaymentOrderRepository orderRepository,
            SupportingDocumentMapper mapper,
            @Value("${application.upload.path:uploads}") String uploadPath
    ) {
        this.supportingDocumentRepository = supportingDocumentRepository;
        this.orderRepository = orderRepository;
        this.mapper = mapper;
        this.root = Paths.get(uploadPath);
    }

    @Transactional
    public SupportingDocument uploadDocument(Long orderId, MultipartFile file) throws IOException {

        // Validation du fichier
        if (file.isEmpty()) {
            throw new BadRequestException("Le fichier est vide");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BadRequestException("Le fichier dépasse la taille maximale autorisée (10 Mo)");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new BadRequestException("Type de fichier non autorisé. Types acceptés : PDF, images, Word, Excel");
        }

        // Création du répertoire order (chemins absolus pour éviter les erreurs de comparaison)
        Path absoluteRoot = root.toAbsolutePath().normalize();
        Path orderDir = absoluteRoot.resolve("order/" + orderId);
        if (!Files.exists(orderDir)) {
            Files.createDirectories(orderDir);
        }

        // Nom du fichier (UUID pour éviter les attaques de path traversal)
        String originalFilename = file.getOriginalFilename() != null
                ? Paths.get(file.getOriginalFilename()).getFileName().toString()
                : "document";
        String filename = UUID.randomUUID() + "_" + originalFilename;
        Path filePath = orderDir.resolve(filename).normalize();

        // Vérification que le chemin résolu est bien dans le répertoire autorisé
        if (!filePath.startsWith(absoluteRoot)) {
            throw new BadRequestException("Chemin de fichier invalide");
        }

        // Sauvegarde du fichier
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Enregistrement en base
        var document = mapper.toSupportingDocument(filename, file, filePath);

        // Lier au order
        var order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("PaymentOrder", orderId));

        document.setPaymentOrder(order);

        return supportingDocumentRepository.save(document);
    }

    public SupportingDocument getDocumentById(Long documentId) {
        return supportingDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("SupportingDocument", documentId));
    }

    public Resource downloadDocument(Long orderId, Long documentId) throws MalformedURLException {
        SupportingDocument document = supportingDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("SupportingDocument", documentId));

        // Verify the document belongs to the order
        if (!document.getPaymentOrder().getId().equals(orderId)) {
            throw new ResourceNotFoundException("Document " + documentId + " does not belong to order " + orderId);
        }

        Path filePath = Paths.get(document.getStoragePath());
        Resource resource = new UrlResource(filePath.toUri());

        if (resource.exists() && resource.isReadable()) {
            log.info("Downloading document: {}", document.getFilename());
            return resource;
        } else {
            log.error("File not found or not readable: {}", filePath);
            throw new ResourceNotFoundException("File not found: " + document.getFilename());
        }
    }

    @Transactional
    public void deleteDocument(Long orderId, Long documentId) {
        SupportingDocument document = supportingDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("SupportingDocument", documentId));

        // Verify the document belongs to the order
        if (!document.getPaymentOrder().getId().equals(orderId)) {
            throw new ResourceNotFoundException("Document " + documentId + " does not belong to order " + orderId);
        }

        // Delete file from filesystem
        try {
            Path filePath = Paths.get(document.getStoragePath());
            Files.deleteIfExists(filePath);
            log.info("Deleted file: {}", filePath);
        } catch (IOException e) {
            log.warn("Could not delete file: {}", e.getMessage());
        }

        // Delete from database
        supportingDocumentRepository.delete(document);
        log.info("Deleted document from database: {}", documentId);
    }
}
