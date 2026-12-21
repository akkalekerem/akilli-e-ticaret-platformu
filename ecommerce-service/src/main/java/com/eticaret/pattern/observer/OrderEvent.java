package com.eticaret.pattern.observer;

import com.eticaret.domain.Order;

import java.time.Instant;

public record OrderEvent(OrderEventType type, Order order, Instant occurredAt) {

    public OrderEvent(OrderEventType type, Order order) {
        this(type, order, Instant.now());
    }
}
