package com.eticaret.pattern;

import com.eticaret.domain.Customer;
import com.eticaret.domain.Order;
import com.eticaret.domain.OrderStatus;
import com.eticaret.exception.InvalidOrderStateException;
import com.eticaret.pattern.payment.PaymentMethod;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderStateTest {

    private Order newOrder() {
        return new Order(new Customer("Test", "test@example.com"));
    }

    private void pay(Order o) {
        o.pay(PaymentMethod.CREDIT_CARD, "tx", BigDecimal.TEN);
    }

    @Test
    void happyPath_pendingToDelivered() {
        Order o = newOrder();
        assertThat(o.getStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        pay(o);
        assertThat(o.getStatus()).isEqualTo(OrderStatus.PAID);
        o.ship();
        assertThat(o.getStatus()).isEqualTo(OrderStatus.SHIPPED);
        o.deliver();
        assertThat(o.getStatus()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(o.getState().allowedActions()).isEmpty();
    }

    @Test
    void cannotShipBeforePayment() {
        Order o = newOrder();
        assertThatThrownBy(o::ship).isInstanceOf(InvalidOrderStateException.class);
        assertThat(o.getStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
    }

    @Test
    void cannotPayTwice() {
        Order o = newOrder();
        pay(o);
        assertThatThrownBy(() -> pay(o)).isInstanceOf(InvalidOrderStateException.class);
    }

    @Test
    void cannotCancelAfterShipping() {
        Order o = newOrder();
        pay(o);
        o.ship();
        assertThatThrownBy(o::cancel).isInstanceOf(InvalidOrderStateException.class);
        assertThat(o.getStatus()).isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    void cancelledOrderIsFinal() {
        Order o = newOrder();
        o.cancel();
        assertThat(o.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThatThrownBy(() -> pay(o)).isInstanceOf(InvalidOrderStateException.class);
    }
}
