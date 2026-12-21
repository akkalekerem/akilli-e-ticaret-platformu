package com.eticaret.pattern.state;

import com.eticaret.domain.Order;
import com.eticaret.domain.OrderStatus;
import com.eticaret.exception.InvalidOrderStateException;

import java.util.List;

/**
 * STATE deseni - Siparişin her durumu ayrı bir sınıftır.
 * Varsayılan olarak her işlem yasaktır; her durum sınıfı yalnızca
 * izin verdiği geçişleri override eder. Böylece servis katmanında
 * "if (status == PAID && ...)" gibi dağınık kontroller olmaz.
 */
public interface OrderState {

    OrderStatus status();

    /** O durumda yapılabilecek işlemler (arayüzde butonları göstermek için). */
    List<String> allowedActions();

    default void pay(Order order) {
        throw notAllowed("ödeme");
    }

    default void ship(Order order) {
        throw notAllowed("kargoya verme");
    }

    default void deliver(Order order) {
        throw notAllowed("teslim");
    }

    default void cancel(Order order) {
        throw notAllowed("iptal");
    }

    private InvalidOrderStateException notAllowed(String action) {
        return new InvalidOrderStateException(
                status() + " durumundaki siparişte " + action + " işlemi yapılamaz");
    }
}
