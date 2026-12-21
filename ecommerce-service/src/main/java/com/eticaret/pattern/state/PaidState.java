package com.eticaret.pattern.state;

import com.eticaret.domain.Order;
import com.eticaret.domain.OrderStatus;

import java.util.List;

/** Ödeme alındı. Kargoya verilebilir; kargodan önce iptal (iade) edilebilir. */
public class PaidState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.PAID;
    }

    @Override
    public List<String> allowedActions() {
        return List.of("ship", "cancel");
    }

    @Override
    public void ship(Order order) {
        order.transitionTo(OrderStates.SHIPPED);
    }

    @Override
    public void cancel(Order order) {
        order.transitionTo(OrderStates.CANCELLED);
    }
}
