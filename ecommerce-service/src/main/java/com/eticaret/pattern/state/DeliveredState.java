package com.eticaret.pattern.state;

import com.eticaret.domain.OrderStatus;

import java.util.List;

/** Son durum: hiçbir işlem yapılamaz. */
public class DeliveredState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.DELIVERED;
    }

    @Override
    public List<String> allowedActions() {
        return List.of();
    }
}
