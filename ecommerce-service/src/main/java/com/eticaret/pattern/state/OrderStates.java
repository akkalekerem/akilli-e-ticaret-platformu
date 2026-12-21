package com.eticaret.pattern.state;

import com.eticaret.domain.OrderStatus;

import java.util.EnumMap;
import java.util.Map;

/**
 * Durum nesneleri alan (field) tutmadığı için her durumdan tek bir örnek yeterlidir.
 * Veritabanında yalnızca OrderStatus enum'u saklanır; bu sınıf enum'u durum nesnesine çevirir.
 */
public final class OrderStates {

    public static final OrderState PENDING_PAYMENT = new PendingPaymentState();
    public static final OrderState PAID = new PaidState();
    public static final OrderState SHIPPED = new ShippedState();
    public static final OrderState DELIVERED = new DeliveredState();
    public static final OrderState CANCELLED = new CancelledState();

    private static final Map<OrderStatus, OrderState> BY_STATUS = new EnumMap<>(OrderStatus.class);

    static {
        for (OrderState s : new OrderState[]{PENDING_PAYMENT, PAID, SHIPPED, DELIVERED, CANCELLED}) {
            BY_STATUS.put(s.status(), s);
        }
    }

    private OrderStates() {
    }

    public static OrderState of(OrderStatus status) {
        return BY_STATUS.get(status);
    }
}
