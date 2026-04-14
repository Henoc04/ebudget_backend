package com.expertise.ebudget.payementorders.controller;

import com.expertise.ebudget.payementorders.entity.order.PaymentOrderRequest;
import com.expertise.ebudget.payementorders.entity.order.PaymentOrderResponse;
import com.expertise.ebudget.payementorders.entity.supportingDocument.SupportingDocument;
import com.expertise.ebudget.payementorders.entity.supportingDocument.SupportingDocumentResponse;
import com.expertise.ebudget.payementorders.mapper.SupportingDocumentMapper;
import com.expertise.ebudget.payementorders.service.PaymentOrderService;
import com.expertise.ebudget.payementorders.service.SupportingDocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.util.ArrayList;
import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api/v1/orders")
@Tag(name = "Payment Orders", description = "Payment order management API")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final PaymentOrderService service;
    private final SupportingDocumentService supportingDocumentService;
    private final SupportingDocumentMapper supportingDocumentMapper;

    /**
     * Create a payment order with optional documents in a single multipart request.
     * The request should contain:
     * - "order": JSON part with PaymentOrderRequest data
     * - "files": (optional) one or more files
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@permissionEvaluator.canCreateOrder() or hasAnyRole('ADMIN','SUPER_ADMIN','MANAGER','REGISSEUR','GESTIONNAIRE','ACCOUNTANT')")
    @Operation(summary = "Create a payment order with documents",
               description = "Creates a new payment order with optional supporting documents in a single request")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Payment order created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Budget or supplier not found"),
            @ApiResponse(responseCode = "500", description = "Error uploading documents")
    })
    public ResponseEntity<PaymentOrderResponse> createPaymentOrderWithDocuments(
            @RequestPart("order") @Valid PaymentOrderRequest request,
            @RequestPart(value = "files", required = false) List<MultipartFile> files) {

        // Create the payment order
        Long orderId = service.createPaymentOrder(request);
        log.info("Payment order created with ID: {}", orderId);

        // Upload documents if provided
        if (files != null && !files.isEmpty()) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    try {
                        SupportingDocument doc = supportingDocumentService.uploadDocument(orderId, file);
                        log.info("Document uploaded successfully: {}", doc.getFilename());
                    } catch (Exception e) {
                        log.error("Error uploading document: {}", e.getMessage(), e);
                        // Continue with other files even if one fails
                    }
                }
            }
        }

        // Return the complete order with documents
        return ResponseEntity.status(HttpStatus.CREATED).body(service.getPaymentOrderById(orderId));
    }

    /**
     * Create a payment order with JSON only (no documents).
     */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("@permissionEvaluator.canCreateOrder() or hasAnyRole('ADMIN','SUPER_ADMIN','MANAGER','REGISSEUR','GESTIONNAIRE','ACCOUNTANT')")
    @Operation(summary = "Create a payment order (JSON)", description = "Creates a new payment order without documents")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Payment order created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Budget or supplier not found")
    })
    public ResponseEntity<Long> createPaymentOrder(@RequestBody @Valid PaymentOrderRequest request) {
        Long orderId = service.createPaymentOrder(request);
        log.info("Payment order created with ID: {}", orderId);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderId);
    }

    @PostMapping(value = "/{orderId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@permissionEvaluator.canCreateOrder() or hasAnyRole('ADMIN','SUPER_ADMIN','MANAGER','REGISSEUR','GESTIONNAIRE','ACCOUNTANT')")
    @Operation(summary = "Upload documents to a payment order", description = "Uploads one or more supporting documents to an existing payment order")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Documents uploaded successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Payment order not found"),
            @ApiResponse(responseCode = "500", description = "Error uploading documents")
    })
    public ResponseEntity<List<SupportingDocumentResponse>> uploadDocuments(
            @PathVariable Long orderId,
            @RequestParam("files") List<MultipartFile> files) {

        List<SupportingDocumentResponse> uploadedDocuments = new ArrayList<>();

        for (MultipartFile file : files) {
            try {
                SupportingDocument doc = supportingDocumentService.uploadDocument(orderId, file);
                uploadedDocuments.add(supportingDocumentMapper.fromSupportingDocument(doc));
                log.info("Document uploaded successfully: {}", doc.getFilename());
            } catch (Exception e) {
                log.error("Error uploading document: {}", e.getMessage(), e);
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
            }
        }

        return ResponseEntity.ok(uploadedDocuments);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get all payment orders", description = "Retrieves list of payment orders (filtered by accessible centers)")
    @ApiResponse(responseCode = "200", description = "List of payment orders retrieved successfully")
    public ResponseEntity<List<PaymentOrderResponse>> getAllPaymentOrders() {
        return ResponseEntity.ok(service.getAllPaymentOrders());
    }

    @GetMapping("/{orderId}")
    @PreAuthorize("@permissionEvaluator.canAccessOrder(#orderId)")
    @Operation(summary = "Get payment order by ID", description = "Retrieves a specific payment order by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Payment order retrieved successfully"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Payment order not found")
    })
    public ResponseEntity<PaymentOrderResponse> getPaymentOrderById(@PathVariable Long orderId) {
        return ResponseEntity.ok(service.getPaymentOrderById(orderId));
    }

    @PutMapping(value = "/{orderId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@permissionEvaluator.canCreateOrder() or hasAnyRole('ADMIN','SUPER_ADMIN','MANAGER','REGISSEUR','GESTIONNAIRE','ACCOUNTANT')")
    @Operation(summary = "Update payment order with documents", description = "Updates an existing payment order with optional new documents")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Payment order updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Payment order not found")
    })
    public ResponseEntity<PaymentOrderResponse> updatePaymentOrderWithDocuments(
            @PathVariable Long orderId,
            @RequestPart("order") @Valid PaymentOrderRequest request,
            @RequestPart(value = "files", required = false) List<MultipartFile> files) {

        PaymentOrderResponse response = service.updatePaymentOrder(orderId, request);
        log.info("Payment order updated with ID: {}", orderId);

        // Upload new documents if provided
        if (files != null && !files.isEmpty()) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    try {
                        SupportingDocument doc = supportingDocumentService.uploadDocument(orderId, file);
                        log.info("Document uploaded successfully: {}", doc.getFilename());
                    } catch (Exception e) {
                        log.error("Error uploading document: {}", e.getMessage(), e);
                    }
                }
            }
            // Refresh to get updated documents list
            response = service.getPaymentOrderById(orderId);
        }

        return ResponseEntity.ok(response);
    }

    @PutMapping(value = "/{orderId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("@permissionEvaluator.canCreateOrder() or hasAnyRole('ADMIN','SUPER_ADMIN','MANAGER','REGISSEUR','GESTIONNAIRE','ACCOUNTANT')")
    @Operation(summary = "Update payment order (JSON)", description = "Updates an existing payment order without documents")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Payment order updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Payment order not found")
    })
    public ResponseEntity<PaymentOrderResponse> updatePaymentOrder(
            @PathVariable Long orderId,
            @RequestBody @Valid PaymentOrderRequest request) {
        return ResponseEntity.ok(service.updatePaymentOrder(orderId, request));
    }

    @GetMapping("/budget/{budgetId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get payment orders by budget", description = "Retrieves all payment orders for a specific budget")
    @ApiResponse(responseCode = "200", description = "List of payment orders retrieved successfully")
    public ResponseEntity<List<PaymentOrderResponse>> getPaymentOrdersByBudget(@PathVariable Long budgetId) {
        return ResponseEntity.ok(service.getPaymentOrdersByBudget(budgetId));
    }

    @GetMapping("/center/{centerId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get payment orders by center", description = "Retrieves all payment orders for a specific center")
    @ApiResponse(responseCode = "200", description = "List of payment orders retrieved successfully")
    public ResponseEntity<List<PaymentOrderResponse>> getPaymentOrdersByCenter(@PathVariable Long centerId) {
        return ResponseEntity.ok(service.getPaymentOrdersByCenter(centerId));
    }

    @PatchMapping("/{orderId}/status")
    @PreAuthorize("@permissionEvaluator.canCreateOrder() or hasAnyRole('ADMIN','SUPER_ADMIN','MANAGER','REGISSEUR','GESTIONNAIRE','ACCOUNTANT')")
    @Operation(summary = "Change payment order status", description = "Updates the status of a payment order")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status updated successfully"),
            @ApiResponse(responseCode = "404", description = "Payment order not found")
    })
    public ResponseEntity<PaymentOrderResponse> changeStatus(
            @PathVariable Long orderId,
            @RequestParam String status,
            @RequestParam(required = false) String comment) {
        return ResponseEntity.ok(service.changeStatus(orderId, status, comment));
    }

    @DeleteMapping("/{orderId}")
    @PreAuthorize("@permissionEvaluator.canCreateOrder() or hasAnyRole('ADMIN','SUPER_ADMIN','MANAGER','REGISSEUR','GESTIONNAIRE','ACCOUNTANT')")
    @Operation(summary = "Delete payment order", description = "Deletes a payment order and its supporting documents")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Payment order deleted successfully"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Payment order not found")
    })
    public ResponseEntity<Void> deletePaymentOrder(@PathVariable Long orderId) {
        service.deletePaymentOrder(orderId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{orderId}/documents/{documentId}/download")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Download a document", description = "Downloads a supporting document by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Document downloaded successfully"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Document not found")
    })
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable Long orderId,
            @PathVariable Long documentId) {
        try {
            SupportingDocument document = supportingDocumentService.getDocumentById(documentId);
            Resource resource = supportingDocumentService.downloadDocument(orderId, documentId);

            String contentType = document.getFileType();
            if (contentType == null) {
                contentType = "application/octet-stream";
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + document.getFilename() + "\"")
                    .body(resource);
        } catch (MalformedURLException e) {
            log.error("Error downloading document: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/{orderId}/documents/{documentId}")
    @PreAuthorize("@permissionEvaluator.canCreateOrder() or hasAnyRole('ADMIN','SUPER_ADMIN','MANAGER','REGISSEUR','GESTIONNAIRE','ACCOUNTANT')")
    @Operation(summary = "Delete a document", description = "Deletes a supporting document by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Document deleted successfully"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Document not found")
    })
    public ResponseEntity<Void> deleteDocument(
            @PathVariable Long orderId,
            @PathVariable Long documentId) {
        supportingDocumentService.deleteDocument(orderId, documentId);
        return ResponseEntity.noContent().build();
    }
}
