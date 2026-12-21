package com.eticaret.dto;

import com.eticaret.domain.Order;
import com.eticaret.domain.OrderItem;
import com.eticaret.domain.OrderStatus;
import com.eticaret.pattern.payment.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        Long customerId,
        String customerName,
        OrderStatus status,
        List<String> allowedActions,
        BigDecimal totalAmount,
        PaymentMethod paymentMethod,
        BigDecimal amountCharged,
        String transactionId,
        Instant createdAt,
        List<Item> items) {

    public record Item(Long productId, String productName, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
        static Item from(OrderItem i) {
            return new Item(i.getProduct().getId(), i.getProduct().getName(), i.getQuantity(),
                    i.getUnitPrice(), i.lineTotal());
        }
    }

    public static OrderResponse from(Order o) {
        return new OrderResponse(
                o.getId(),
                o.getCustomer().getId(),
                o.getCustomer().getName(),
                o.getStatus(),
                o.getState().allowedActions(),
                o.getTotalAmount(),
                o.getPaymentMethod(),
                o.getAmountCharged(),
                o.getTransactionId(),
                o.getCreatedAt(),
                o.getItems().stream().map(Item::from).toList());
    }
}
