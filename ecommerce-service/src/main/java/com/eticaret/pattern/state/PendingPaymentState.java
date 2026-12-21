package com.eticaret.pattern.state;

import com.eticaret.domain.Order;
import com.eticaret.domain.OrderStatus;

import java.util.List;

/** Sipariş oluşturuldu, ödeme bekleniyor. Ödenebilir veya iptal edilebilir. */
public class PendingPaymentState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.PENDING_PAYMENT;
    }

    @Override
    public List<String> allowedActions() {
        return List.of("pay", "cancel");
    }

    @Override
    public void pay(Order order) {
        order.transitionTo(OrderStates.PAID);
    }

    @Override
    public void cancel(Order order) {
        order.transitionTo(OrderStates.CANCELLED);
    }
}
