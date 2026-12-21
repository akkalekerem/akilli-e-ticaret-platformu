package com.eticaret.pattern.state;

import com.eticaret.domain.OrderStatus;

import java.util.List;

/** Son durum: hiçbir işlem yapılamaz. */
public class CancelledState implements OrderState {

    @Override
    public OrderStatus status() {
        return OrderStatus.CANCELLED;
    }

    @Override
    public List<String> allowedActions() {
        return List.of();
    }
}
