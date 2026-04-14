package com.expertise.ebudget.payementorders.security;

import com.expertise.ebudget.common.security.context.SecurityContext;
import com.expertise.ebudget.common.security.context.SecurityContextHolder;
import com.expertise.ebudget.payementorders.entity.budget.BudgetClient;
import com.expertise.ebudget.payementorders.entity.budget.BudgetResponse;
import com.expertise.ebudget.payementorders.entity.order.PaymentOrder;
import com.expertise.ebudget.payementorders.entity.supplier.Supplier;
import com.expertise.ebudget.payementorders.repository.PaymentOrderRepository;
import com.expertise.ebudget.payementorders.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Slf4j
@Component("permissionEvaluator")
@RequiredArgsConstructor
public class OrderPermissionEvaluator {

    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_SUPER_ADMIN = "SUPER_ADMIN";
    private static final String ROLE_MANAGER = "MANAGER";
    private static final String ROLE_REGISSEUR = "REGISSEUR";
    private static final String ROLE_GESTIONNAIRE = "GESTIONNAIRE";
    private static final String ROLE_CHEF_CENTRE = "CHEF_CENTRE";
    private static final String ROLE_STAS = "STAS";

    private static final String PERM_READ = "_READ";
    private static final String PERM_CREATE = "_CREATE";
    private static final String PERM_UPDATE = "_UPDATE";
    private static final String PERM_APPROVE = "_APPROVE";

    private final PaymentOrderRepository orderRepository;
    private final SupplierRepository supplierRepository;
    private final BudgetClient budgetClient;

    public boolean canCreateOrder() {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) return false;
        return context.hasAnyRole(ROLE_ADMIN, ROLE_SUPER_ADMIN, ROLE_MANAGER, "ACCOUNTANT", ROLE_REGISSEUR, ROLE_GESTIONNAIRE)
                || context.hasPermission("ORDER_CREATE");
    }

    public boolean canApproveOrder() {
        SecurityContext context = SecurityContextHolder.getContext();
        return context != null && context.hasAnyRole(
                ROLE_ADMIN, ROLE_SUPER_ADMIN, ROLE_REGISSEUR, ROLE_CHEF_CENTRE);
    }

    public boolean canAccessOrder(Long orderId) {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            return false;
        }

        if (context.hasAnyRole(ROLE_ADMIN, ROLE_SUPER_ADMIN, ROLE_REGISSEUR, ROLE_GESTIONNAIRE, ROLE_CHEF_CENTRE)) {
            return true;
        }

        Optional<PaymentOrder> order = orderRepository.findById(orderId);
        if (order.isEmpty()) {
            return false;
        }

        Long budgetId = order.get().getBudgetId();
        Optional<BudgetResponse> budget = budgetClient.findBudgetById(budgetId);

        return budget.map(b -> context.canAccessCenter(b.centerId())).orElse(false);
    }

    public boolean canAccessSupplier(Long supplierId) {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            return false;
        }

        if (context.hasAnyRole(ROLE_ADMIN, ROLE_SUPER_ADMIN, ROLE_REGISSEUR, ROLE_GESTIONNAIRE)) {
            return true;
        }

        Optional<Supplier> supplier = supplierRepository.findById(supplierId);
        return supplier.map(s -> context.canAccessCenter(s.getCenterId())).orElse(false);
    }

    public boolean canCreateSupplier() {
        SecurityContext context = SecurityContextHolder.getContext();
        return context != null && context.hasAnyRole(
                ROLE_ADMIN, "ACCOUNTANT", ROLE_MANAGER, ROLE_REGISSEUR, ROLE_GESTIONNAIRE);
    }

    /**
     * Generic permission check with role-based fallback for REGISSEUR, CHEF_CENTRE, STAS, MANAGER.
     */
    public boolean hasPermission(String permission) {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            return false;
        }
        if (context.hasAnyRole(ROLE_SUPER_ADMIN, ROLE_ADMIN)) {
            return true;
        }
        return hasPermissionByRole(context, permission) || context.hasPermission(permission);
    }

    private boolean hasPermissionByRole(SecurityContext context, String permission) {
        boolean isRead = permission.endsWith(PERM_READ);
        boolean isCreate = permission.endsWith(PERM_CREATE);
        boolean isUpdate = permission.endsWith(PERM_UPDATE);
        boolean isApprove = permission.endsWith(PERM_APPROVE);

        if (context.hasRole(ROLE_REGISSEUR) && (isRead || isCreate || isUpdate || isApprove)) {
            return true;
        }
        if (context.hasRole(ROLE_GESTIONNAIRE) && (isRead || isCreate || isUpdate)) {
            return true;
        }
        if (context.hasAnyRole(ROLE_CHEF_CENTRE, ROLE_STAS) && (isRead || isApprove)) {
            return true;
        }
        return context.hasRole(ROLE_MANAGER) && (isRead || isCreate || isUpdate);
    }
}
