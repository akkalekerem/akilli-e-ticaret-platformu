package com.eticaret.pattern;

import com.eticaret.domain.Customer;
import com.eticaret.domain.Order;
import com.eticaret.pattern.observer.OrderEvent;
import com.eticaret.pattern.observer.OrderEventPublisher;
import com.eticaret.pattern.observer.OrderEventType;
import com.eticaret.pattern.observer.OrderObserver;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OrderEventPublisherTest {

    @Test
    void allSubscribedObserversAreNotified_andUnsubscribedAreNot() {
        List<String> calls = new ArrayList<>();
        OrderObserver a = e -> calls.add("A:" + e.type());
        OrderObserver b = e -> calls.add("B:" + e.type());

        OrderEventPublisher publisher = new OrderEventPublisher(List.of(a));
        publisher.subscribe(b);
        publisher.publish(new OrderEvent(OrderEventType.PAID, new Order(new Customer("x", "x@x.com"))));
        assertThat(calls).containsExactly("A:PAID", "B:PAID");

        publisher.unsubscribe(a);
        publisher.publish(new OrderEvent(OrderEventType.SHIPPED, new Order(new Customer("x", "x@x.com"))));
        assertThat(calls).containsExactly("A:PAID", "B:PAID", "B:SHIPPED");
    }
}
