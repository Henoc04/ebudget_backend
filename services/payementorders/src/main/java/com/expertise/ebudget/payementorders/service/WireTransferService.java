package com.expertise.ebudget.payementorders.service;

import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import com.expertise.ebudget.payementorders.entity.budget.BudgetClient;
import com.expertise.ebudget.payementorders.entity.center.CenterClient;
import com.expertise.ebudget.payementorders.entity.center.CenterResponse;
import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransfer;
import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransferRequest;
import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransferResponse;
import com.expertise.ebudget.payementorders.entity.wiretransfer.WireTransferStatus;
import com.expertise.ebudget.payementorders.exception.BadRequestException;
import com.expertise.ebudget.payementorders.exception.ResourceNotFoundException;
import com.expertise.ebudget.payementorders.mapper.WireTransferMapper;
import com.expertise.ebudget.payementorders.repository.WireTransferRepository;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class WireTransferService {

    private static final Logger log = LoggerFactory.getLogger(WireTransferService.class);

    private final WireTransferRepository repository;
    private final BudgetClient budgetClient;
    private final CenterClient centerClient;
    private final WireTransferMapper mapper;

    @Transactional
    public Long createWireTransfer(@Valid WireTransferRequest req) {
        log.info("Creating wire transfer for budget ID: {}", req.budgetId());

        var budget = budgetClient.findBudgetById(req.budgetId())
                .orElseThrow(() -> new ResourceNotFoundException("Budget", req.budgetId()));

        Long centerId = budget.centerId();

        if (centerId != null) {
            centerClient.findById(centerId).ifPresent(center -> {
                List<WireTransferStatus> countedStatuses = List.of(
                        WireTransferStatus.COMPLETED,
                        WireTransferStatus.PENDING,
                        WireTransferStatus.APPROVED
                );
                BigDecimal existingTotal = repository.sumAmountByCenterIdAndStatusIn(centerId, countedStatuses);
                BigDecimal projectedTotal = existingTotal.add(req.amount());
                if (projectedTotal.compareTo(center.amount()) > 0) {
                    throw new BadRequestException(String.format(
                            "Alerte solde bancaire : le total des virements (%s) dépasserait le solde du centre (%s)",
                            projectedTotal, center.amount()));
                }
            });
        }

        String createdBy = getCurrentUsername();
        WireTransfer wireTransfer = mapper.toWireTransfer(req, createdBy);
        wireTransfer.setCenterId(centerId);

        Long id = repository.save(wireTransfer).getId();
        log.info("Wire transfer created with ID: {}", id);
        return id;
    }

    public List<WireTransferResponse> getAllWireTransfers() {
        log.info("Fetching all wire transfers");
        SecurityContext context = SecurityContextHolder.getContext();

        if (context == null) {
            log.warn("No security context found");
            return List.of();
        }

        List<WireTransfer> transfers = repository.findAll();

        if (context.hasRole("SUPER_ADMIN")) {
            log.debug("SUPER_ADMIN user {} - returning all wire transfers", context.getUsername());
            return transfers.stream().map(mapper::fromWireTransfer).toList();
        }

        Set<Long> accessibleCenterIds = getAccessibleCenterIds(context);
        if (accessibleCenterIds.isEmpty()) {
            log.warn("User {} has no accessible centers", context.getUsername());
            return List.of();
        }

        List<WireTransferResponse> filtered = transfers.stream()
                .filter(wt -> wt.getCenterId() != null && accessibleCenterIds.contains(wt.getCenterId()))
                .map(mapper::fromWireTransfer)
                .toList();

        log.debug("Filtered wire transfers for user {}: {} accessible out of {}",
                context.getUsername(), filtered.size(), transfers.size());

        return filtered;
    }

    public WireTransferResponse getWireTransferById(Long id) {
        log.info("Fetching wire transfer with ID: {}", id);
        WireTransfer wt = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("WireTransfer", id));
        return mapper.fromWireTransfer(wt);
    }

    public List<WireTransferResponse> getWireTransfersByBudget(Long budgetId) {
        log.info("Fetching wire transfers for budget ID: {}", budgetId);
        return repository.findByBudgetId(budgetId).stream()
                .map(mapper::fromWireTransfer)
                .toList();
    }

    @Transactional
    public WireTransferResponse updateWireTransfer(@Valid WireTransferRequest req) {
        log.info("Updating wire transfer with ID: {}", req.id());

        if (req.id() == null) {
            throw new BadRequestException("Wire transfer ID must be provided for update");
        }

        WireTransfer existing = repository.findById(req.id())
                .orElseThrow(() -> new ResourceNotFoundException("WireTransfer", req.id()));

        if (existing.getStatus() != WireTransferStatus.DRAFT) {
            throw new BadRequestException(String.format(
                    "Wire transfer with ID %d cannot be edited because its status is %s. Only DRAFT transfers can be edited.",
                    req.id(), existing.getStatus()));
        }

        existing.setBudgetId(req.budgetId());
        existing.setAmount(req.amount());
        existing.setRecipientName(req.recipientName());
        existing.setRecipientAccount(req.recipientAccount());
        existing.setRecipientBank(req.recipientBank());
        existing.setDescription(req.description());
        existing.setDate(req.date() != null ? req.date().atStartOfDay() : null);

        if (req.reference() != null && !req.reference().isBlank()) {
            existing.setReference(req.reference());
        }

        existing.setUpdatedAt(LocalDateTime.now());

        WireTransfer saved = repository.save(existing);
        log.info("Wire transfer updated with ID: {}", saved.getId());
        return mapper.fromWireTransfer(saved);
    }

    @Transactional
    public WireTransferResponse changeStatus(Long id, WireTransferStatus newStatus, String comment) {
        log.info("Changing status of wire transfer ID: {} to {}", id, newStatus);

        WireTransfer wt = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("WireTransfer", id));

        validateStatusTransition(wt.getStatus(), newStatus, id);

        String currentUser = getCurrentUsername();

        if (newStatus == WireTransferStatus.APPROVED || newStatus == WireTransferStatus.REJECTED) {
            wt.setApprovedBy(currentUser);
        }

        if (newStatus == WireTransferStatus.COMPLETED) {
            // Deduct amount from center balance
            if (wt.getCenterId() != null) {
                centerClient.findById(wt.getCenterId()).ifPresent(center -> {
                    BigDecimal newBalance = center.amount().subtract(wt.getAmount());
                    CenterResponse updated = new CenterResponse(
                            center.id(),
                            center.name(),
                            center.location(),
                            center.manager(),
                            newBalance,
                            center.iban(),
                            center.regionId()
                    );
                    centerClient.updateCenter(updated);
                    log.info("Center {} balance updated to {} after wire transfer {} completion",
                            center.id(), newBalance, id);
                });
            }
        }

        wt.setStatus(newStatus);
        wt.setUpdatedAt(LocalDateTime.now());

        if (comment != null && !comment.isBlank()) {
            log.info("Status change comment for wire transfer {}: {}", id, comment);
        }

        WireTransfer saved = repository.save(wt);
        log.info("Wire transfer {} status changed to {}", id, newStatus);
        return mapper.fromWireTransfer(saved);
    }

    @Transactional
    public void deleteWireTransfer(Long id) {
        log.info("Deleting wire transfer with ID: {}", id);

        WireTransfer wt = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("WireTransfer", id));

        if (wt.getStatus() != WireTransferStatus.DRAFT) {
            throw new BadRequestException(String.format(
                    "Wire transfer with ID %d cannot be deleted because its status is %s. Only DRAFT transfers can be deleted.",
                    id, wt.getStatus()));
        }

        repository.deleteById(id);
        log.info("Wire transfer deleted with ID: {}", id);
    }

    // ============== Private helpers ==============

    private String getCurrentUsername() {
        SecurityContext context = SecurityContextHolder.getContext();
        return context != null ? context.getUsername() : "system";
    }

    private Set<Long> getAccessibleCenterIds(SecurityContext context) {
        if (context.hasRole("ADMIN")) {
            List<CenterResponse> centers = centerClient.getAllCenters();
            return centers.stream()
                    .map(CenterResponse::id)
                    .collect(Collectors.toSet());
        } else {
            Set<Long> assignedCenterIds = context.getAccessibleCenterIds();
            return assignedCenterIds != null ? assignedCenterIds : Set.of();
        }
    }

    private void validateStatusTransition(WireTransferStatus current, WireTransferStatus next, Long id) {
        boolean valid = switch (current) {
            case DRAFT -> next == WireTransferStatus.PENDING;
            case PENDING -> next == WireTransferStatus.APPROVED || next == WireTransferStatus.REJECTED;
            case APPROVED -> next == WireTransferStatus.COMPLETED;
            case REJECTED, COMPLETED -> false;
        };

        if (!valid) {
            throw new BadRequestException(String.format(
                    "Invalid status transition for wire transfer %d: %s -> %s",
                    id, current, next));
        }
    }
}
