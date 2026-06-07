package com.example.demo.jws_session20_bai3.service;

import com.example.demo.jws_session20_bai3.dto.OrderSummaryDTO;
import com.example.demo.jws_session20_bai3.entity.AppUser;
import com.example.demo.jws_session20_bai3.entity.OrderItem;
import com.example.demo.jws_session20_bai3.entity.OrderStatus;
import com.example.demo.jws_session20_bai3.entity.Product;
import com.example.demo.jws_session20_bai3.entity.PurchaseOrder;
import com.example.demo.jws_session20_bai3.repository.PurchaseOrderRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderSummaryService {

    private final PurchaseOrderRepository purchaseOrderRepository;

    public OrderSummaryService(PurchaseOrderRepository purchaseOrderRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
    }

    @Transactional(readOnly = true)
    public OrderSummaryDTO getMySummary() {
        Long currentUserId = currentUserId();
        List<PurchaseOrder> completedOrders = purchaseOrderRepository
                .findAllByUserIdWithItems(currentUserId)
                .stream()
                .filter(order -> OrderStatus.COMPLETED.equals(order.getStatus()))
                .toList();

        double totalSpent = completedOrders
                .stream()
                .flatMap(order -> order.getItems().stream())
                .mapToDouble(this::lineTotal)
                .sum();

        List<String> purchasedItems = completedOrders
                .stream()
                .flatMap(order -> order.getItems().stream())
                .map(OrderItem::getProduct)
                .filter(Objects::nonNull)
                .map(Product::getName)
                .distinct()
                .toList();

        return new OrderSummaryDTO(totalSpent, purchasedItems);
    }

    private double lineTotal(OrderItem item) {
        return item.getUnitPrice()
                .multiply(BigDecimal.valueOf(item.getQuantity()))
                .doubleValue();
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AppUser user)) {
            throw new BadCredentialsException("User is not authenticated");
        }
        return user.getId();
    }
}
