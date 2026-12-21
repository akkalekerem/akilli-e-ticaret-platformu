package com.eticaret.pattern.state;

import com.eticaret.domain.Order;
import com.eticaret.domain.OrderStatus;

import java.util.List;

/** Kargoda. Artık iptal edilemez, yalnızca teslim edilebilir. */
public class ShippedState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.SHIPPED;
    }

    @Override
    public List<String> allowedActions() {
        return List.of("deliver");
    }

    @Override
    public void deliver(Order order) {
        order.transitionTo(OrderStates.DELIVERED);
    }
}
