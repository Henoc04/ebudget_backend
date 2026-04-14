package com.expertise.ebudget.payementorders.service;


import com.expertise.ebudget.common.security.annotation.Auditable;
import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import com.expertise.ebudget.payementorders.entity.budget.BudgetClient;
import com.expertise.ebudget.payementorders.entity.budget.BudgetResponse;
import com.expertise.ebudget.payementorders.entity.budget.SubActivityRequest;
import com.expertise.ebudget.payementorders.entity.center.CenterClient;
import com.expertise.ebudget.payementorders.entity.center.CenterResponse;
import com.expertise.ebudget.payementorders.entity.user.NotificationClient;
import com.expertise.ebudget.payementorders.entity.user.NotificationRequest;
import com.expertise.ebudget.payementorders.entity.user.UserClient;
import com.expertise.ebudget.payementorders.entity.order.PaymentOrder;
import com.expertise.ebudget.payementorders.entity.order.PaymentOrderRequest;
import com.expertise.ebudget.payementorders.entity.order.PaymentOrderResponse;
import com.expertise.ebudget.payementorders.entity.order.PaymentOrderStatus;
import com.expertise.ebudget.payementorders.exception.BadRequestException;
import com.expertise.ebudget.payementorders.exception.ResourceNotFoundException;
import com.expertise.ebudget.payementorders.mapper.PaymentOrderMapper;
import com.expertise.ebudget.payementorders.repository.PaymentOrderRepository;
import com.expertise.ebudget.payementorders.repository.SupplierRepository;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class PaymentOrderService {

    private static final Logger log = LoggerFactory.getLogger(PaymentOrderService.class);

    private final PaymentOrderRepository paymentOrderRepository;
    private final BudgetClient budgetClient;
    private final CenterClient centerClient;
    private final UserClient userClient;
    private final NotificationClient notificationClient;
    private final SupplierRepository supplierRepository;
    private final PaymentOrderMapper mapper;

    @Transactional
    @Auditable(action = "CREATE", resource = "PAYMENT_ORDER", logRequest = true, description = "Create payment order")
    public Long createPaymentOrder(@Valid PaymentOrderRequest request) {
        log.info("Creating payment order for budget ID: {}", request.budgetId());

        var budget = budgetClient.findBudgetById(request.budgetId())
                .orElseThrow(() -> new ResourceNotFoundException("Budget", request.budgetId()));

        var supplier = supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", request.supplierId()));

        // Vérification de la cohérence du solde bancaire
        // On somme uniquement les ordres en attente (non encore approuvés/déduits du solde)
        if (budget.centerId() != null) {
            centerClient.findById(budget.centerId()).ifPresent(center -> {
                BigDecimal pendingTotal = paymentOrderRepository.sumPendingAmountByBudgetId(request.budgetId());
                BigDecimal projectedTotal = pendingTotal.add(request.amount());
                if (projectedTotal.compareTo(center.amount()) > 0) {
                    throw new BadRequestException(String.format(
                            "Alerte solde bancaire : le total des dépenses en attente (%s) dépasserait le solde disponible du centre (%s)",
                            projectedTotal, center.amount()));
                }
            });
        }

        updateSubActivities(request);

        var order = mapper.toPaymentOrder(supplier, request);
        order.setCenterId(budget.centerId());
        Long orderId = paymentOrderRepository.save(order).getId();
        log.info("Payment order created with ID: {}", orderId);
        return orderId;
    }

    @Transactional(readOnly = true)
    public List<PaymentOrderResponse> getAllPaymentOrders() {
        log.info("Fetching all payment orders");
        SecurityContext context = SecurityContextHolder.getContext();

        if (context == null) {
            log.warn("No security context found");
            return List.of();
        }

        List<PaymentOrder> orders = paymentOrderRepository.findAll();

        // Filter payment orders based on user access to budgets
        orders = filterPaymentOrdersByAccess(context, orders);

        return orders.stream()
                .map(mapper::fromPaymentOrder)
                .toList();
    }

    @Transactional(readOnly = true)
    public PaymentOrderResponse getPaymentOrderById(Long orderId) {
        log.info("Fetching payment order with ID: {}", orderId);
        SecurityContext context = SecurityContextHolder.getContext();

        PaymentOrder order = paymentOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("PaymentOrder", orderId));

        // Verify access
        if (context != null && !canAccessPaymentOrder(context, order)) {
            log.warn("User {} denied access to payment order {}", context.getUsername(), orderId);
            throw new AccessDeniedException("You don't have access to this payment order");
        }

        return mapper.fromPaymentOrder(order);
    }

    @Transactional
    @Auditable(action = "UPDATE", resource = "PAYMENT_ORDER", logRequest = true, description = "Update payment order")
    public PaymentOrderResponse updatePaymentOrder(Long orderId, @Valid PaymentOrderRequest request) {
        log.info("Updating payment order with ID: {}", orderId);
        SecurityContext context = SecurityContextHolder.getContext();

        PaymentOrder existingOrder = paymentOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("PaymentOrder", orderId));

        // Verify access
        if (context != null && !canAccessPaymentOrder(context, existingOrder)) {
            log.warn("User {} denied access to update payment order {}", context.getUsername(), orderId);
            throw new AccessDeniedException("You don't have access to modify this payment order");
        }

        budgetClient.findBudgetById(request.budgetId())
                .orElseThrow(() -> new ResourceNotFoundException("Budget", request.budgetId()));

        var supplier = supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", request.supplierId()));

        // Update the existing order
        existingOrder.setOrderNumber(request.orderNumber());
        existingOrder.setPaymentMethod(request.paymentMethod());
        existingOrder.setAmount(request.amount());
        existingOrder.setDate(request.date());
        existingOrder.setBudgetId(request.budgetId());
        existingOrder.setLineCode(request.lineCode());
        existingOrder.setStatus(request.status());
        existingOrder.setDescription(request.description());
        existingOrder.setListSubActivitiesIds(request.listSubActivities().stream()
                .map(sub -> sub.id())
                .toList());
        existingOrder.setSupplier(supplier);

        updateSubActivities(request);

        PaymentOrder updatedOrder = paymentOrderRepository.save(existingOrder);
        log.info("Payment order updated with ID: {}", orderId);
        return mapper.fromPaymentOrder(updatedOrder);
    }

    @Transactional(readOnly = true)
    public List<PaymentOrderResponse> getPaymentOrdersByBudget(Long budgetId) {
        log.info("Fetching payment orders for budget ID: {}", budgetId);
        return paymentOrderRepository.findByBudgetId(budgetId).stream()
                .map(mapper::fromPaymentOrder)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentOrderResponse> getPaymentOrdersByCenter(Long centerId) {
        log.info("Fetching payment orders for center ID: {}", centerId);
        return paymentOrderRepository.findByCenterId(centerId).stream()
                .map(mapper::fromPaymentOrder)
                .toList();
    }

    @Transactional
    public PaymentOrderResponse changeStatus(Long orderId, String status) {
        return doChangeStatus(orderId, status, null);
    }

    @Transactional
    public PaymentOrderResponse changeStatus(Long orderId, String status, String comment) {
        return doChangeStatus(orderId, status, comment);
    }

    private PaymentOrderResponse doChangeStatus(Long orderId, String status, String comment) {
        log.info("Changing status of payment order {} to {}", orderId, status);
        PaymentOrder order = paymentOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("PaymentOrder", orderId));

        PaymentOrderStatus newStatus;
        try {
            newStatus = PaymentOrderStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Statut invalide : " + status);
        }

        if (order.getStatus() != null) {
            PaymentOrderStatus currentStatus;
            try {
                currentStatus = PaymentOrderStatus.valueOf(order.getStatus().toUpperCase());
                if (!currentStatus.canTransitionTo(newStatus)) {
                    throw new BadRequestException(String.format(
                            "Transition de statut invalide : %s → %s", currentStatus, newStatus));
                }
            } catch (IllegalArgumentException e) {
                log.warn("Statut actuel inconnu '{}', transition autorisée", order.getStatus());
            }
        }

        order.setStatus(newStatus.name());
        if (comment != null && !comment.isBlank()) {
            order.setCorrectionComment(comment);
        } else if (newStatus != PaymentOrderStatus.CORRECTION_REQUESTED) {
            order.setCorrectionComment(null);
        }
        SecurityContext context = SecurityContextHolder.getContext();
        String actor = context != null ? context.getUsername() : null;
        PaymentOrderResponse response = mapper.fromPaymentOrder(paymentOrderRepository.save(order));

        // Déduire le montant du solde bancaire du centre lors de la validation finale
        if (newStatus == PaymentOrderStatus.APPROVED || newStatus == PaymentOrderStatus.FBP_VALIDATED) {
            deductCenterBalance(order);
        }

        sendOrderStatusNotifications(order, newStatus, actor);
        return response;
    }

    /**
     * Déduit le montant de la facture du solde bancaire du centre concerné.
     * Appelé uniquement lors du passage au statut APPROVED ou FBP_VALIDATED.
     */
    private void deductCenterBalance(PaymentOrder order) {
        if (order.getCenterId() == null) {
            log.warn("Ordre #{} sans centerId — déduction du solde ignorée", order.getId());
            return;
        }
        try {
            centerClient.findById(order.getCenterId()).ifPresent(center -> {
                BigDecimal newBalance = center.amount().subtract(order.getAmount());
                centerClient.updateBalance(order.getCenterId(), newBalance);
                log.info("Solde bancaire centre#{} mis à jour après validation ordre#{} : {} → {} (déduction : -{})",
                        order.getCenterId(), order.getId(), center.amount(), newBalance, order.getAmount());
            });
        } catch (Exception e) {
            throw new BadRequestException("Impossible de mettre à jour le solde bancaire du centre pour l'ordre #"
                    + order.getId() + " : " + e.getMessage());
        }
    }

    private void sendOrderStatusNotifications(PaymentOrder order, PaymentOrderStatus newStatus, String actor) {
        try {
            String title = "Ordre de paiement #" + order.getId() + " — statut mis à jour";
            String message = switch (newStatus) {
                case PENDING              -> "La facture a été soumise et est en attente de validation.";
                case APPROVED             -> "La facture a été approuvée.";
                case REJECTED             -> "La facture a été rejetée.";
                case CORRECTION_REQUESTED -> "Des corrections ont été demandées sur la facture.";
                case FOR_SIGNATURE        -> "La facture est prête pour signature.";
                case PAID                 -> "La facture a été marquée comme payée.";
                case NOTE_REQUESTED       -> "Une demande de note a été émise pour la facture FBP.";
                case STAS_VALIDATION      -> "La facture FBP est transmise pour validation STAS.";
                case PROVISIONAL_INVOICE  -> "La facture prévisionnelle FBP a été générée.";
                case FBP_VALIDATED        -> "La facture FBP a été définitivement validée.";
                default                   -> "Le statut de la facture a été mis à jour.";
            };
            String type = (newStatus == PaymentOrderStatus.REJECTED || newStatus == PaymentOrderStatus.CORRECTION_REQUESTED)
                    ? "WARNING" : "SUCCESS";
            String link = "/payment-orders";

            if (order.getCenterId() != null) {
                var users = userClient.getUsersByCenter(order.getCenterId());
                if (users != null) {
                    users.stream()
                         .filter(u -> u != null && u.getUsername() != null && !u.getUsername().equals(actor))
                         .forEach(u -> notificationClient.createNotification(
                             NotificationRequest.builder()
                                 .recipientUsername(u.getUsername())
                                 .title(title)
                                 .message(message)
                                 .type(type)
                                 .category("ORDER")
                                 .link(link)
                                 .build()
                         ));
                }
            }
        } catch (Exception e) {
            log.warn("Failed to send order status notifications for order {}: {}", order.getId(), e.getMessage());
        }
    }

    @Transactional
    @Auditable(action = "DELETE", resource = "PAYMENT_ORDER", description = "Delete payment order")
    public void deletePaymentOrder(Long orderId) {
        log.info("Deleting payment order with ID: {}", orderId);
        SecurityContext context = SecurityContextHolder.getContext();

        PaymentOrder order = paymentOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("PaymentOrder", orderId));

        // Verify access
        if (context != null && !canAccessPaymentOrder(context, order)) {
            log.warn("User {} denied access to delete payment order {}", context.getUsername(), orderId);
            throw new AccessDeniedException("You don't have access to delete this payment order");
        }

        paymentOrderRepository.deleteById(orderId);
        log.info("Payment order deleted with ID: {}", orderId);
    }

    private void updateSubActivities(PaymentOrderRequest request) {
        for (var subActivity : request.listSubActivities()) {
            var sub = budgetClient.findSubActivityById(subActivity.id())
                    .orElseThrow(() -> new ResourceNotFoundException("SubActivity", subActivity.id()));

            if (!sub.frequency().equals(subActivity.frequency()) ||
                    !sub.quantity().equals(subActivity.quantity()) ||
                    !sub.unitCost().equals(subActivity.unitCost())) {

                int paidFrequency = subActivity.frequency();
                int quantityPaid = subActivity.quantity();
                BigDecimal actualUnitCost = subActivity.unitCost();

                SubActivityRequest subActivityRequest = new SubActivityRequest(
                        sub.id(),
                        sub.name(),
                        sub.quantity(),
                        sub.frequency(),
                        sub.unitCost(),
                        sub.activityId(),
                        sub.nomenclature().id(),
                        sub.financing().id(),
                        paidFrequency,
                        quantityPaid,
                        actualUnitCost
                );

                budgetClient.updatingSubActivity(subActivityRequest);
                log.debug("Updated sub-activity ID: {}", sub.id());
            }
        }
    }

    // ============== Helper methods for access control ==============

    /** Statuses that a REGISSEUR is allowed to see (submitted orders only, not drafts). */
    private static final Set<String> REGISSEUR_VISIBLE_STATUSES = Set.of(
            "PENDING", "CORRECTION_REQUESTED", "FOR_SIGNATURE", "APPROVED",
            "REJECTED", "PAID", "COMPLETED", "SUBMITTED"
    );

    /**
     * Filter payment orders based on user role and accessible budgets.
     * - SUPER_ADMIN: can see all payment orders
     * - REGISSEUR: can only see submitted orders (not DRAFT) from their accessible centers
     * - ADMIN: can only see payment orders from budgets of centers they created
     * - Others (GESTIONNAIRE/MANAGER): can only see payment orders from budgets of their assigned centers
     */
    private List<PaymentOrder> filterPaymentOrdersByAccess(SecurityContext context, List<PaymentOrder> orders) {
        if (context.hasRole("SUPER_ADMIN")) {
            log.debug("SUPER_ADMIN user {} - returning all payment orders", context.getUsername());
            return orders;
        }

        Set<Long> accessibleBudgetIds = getAccessibleBudgetIds(context);
        if (accessibleBudgetIds.isEmpty()) {
            log.warn("User {} has no accessible budgets", context.getUsername());
            return List.of();
        }

        List<PaymentOrder> filteredOrders = orders.stream()
                .filter(order -> accessibleBudgetIds.contains(order.getBudgetId()))
                .filter(order -> !context.hasRole("REGISSEUR") ||
                        (order.getStatus() != null && REGISSEUR_VISIBLE_STATUSES.contains(order.getStatus().toUpperCase())))
                .toList();

        log.debug("Filtered payment orders for user {}: {} orders accessible out of {}",
                context.getUsername(), filteredOrders.size(), orders.size());

        return filteredOrders;
    }

    /**
     * Check if the current user can access a specific payment order.
     * - SUPER_ADMIN: can access all payment orders
     * - REGISSEUR: can only access submitted orders (not DRAFT)
     * - ADMIN: can only access payment orders from budgets of centers they created
     * - Others (GESTIONNAIRE/MANAGER): can only access payment orders from budgets of their assigned centers
     */
    private boolean canAccessPaymentOrder(SecurityContext context, PaymentOrder order) {
        if (context == null) {
            return false;
        }

        // SUPER_ADMIN can access all
        if (context.hasRole("SUPER_ADMIN")) {
            return true;
        }

        // REGISSEUR cannot see DRAFT orders
        if (context.hasRole("REGISSEUR") &&
                (order.getStatus() == null || !REGISSEUR_VISIBLE_STATUSES.contains(order.getStatus().toUpperCase()))) {
            return false;
        }

        // Get accessible budget IDs based on role
        Set<Long> accessibleBudgetIds = getAccessibleBudgetIds(context);
        return accessibleBudgetIds.contains(order.getBudgetId());
    }

    /**
     * Get the list of budget IDs that the current user can access.
     * - ADMIN: budgets from centers they created
     * - Others: budgets from their assigned centers
     */
    private Set<Long> getAccessibleBudgetIds(SecurityContext context) {
        Set<Long> accessibleCenterIds = getAccessibleCenterIds(context);

        if (accessibleCenterIds.isEmpty()) {
            return Set.of();
        }

        // Get all budgets from accessible centers
        return accessibleCenterIds.stream()
                .flatMap(centerId -> budgetClient.findBudgetsByCenterId(centerId).stream())
                .map(BudgetResponse::id)
                .collect(Collectors.toSet());
    }

    /**
     * Get the list of center IDs that the current user can access.
     * - ADMIN: centers they created
     * - Others: their assigned centers
     */
    private Set<Long> getAccessibleCenterIds(SecurityContext context) {
        if (context.hasRole("ADMIN")) {
            // ADMIN can access centers they created
            List<CenterResponse> centers = centerClient.getAllCenters();
            return centers.stream()
                    .map(CenterResponse::id)
                    .collect(Collectors.toSet());
        } else {
            // Others (MANAGER) access their assigned centers
            Set<Long> assignedCenterIds = context.getAccessibleCenterIds();
            return assignedCenterIds != null ? assignedCenterIds : Set.of();
        }
    }
}
