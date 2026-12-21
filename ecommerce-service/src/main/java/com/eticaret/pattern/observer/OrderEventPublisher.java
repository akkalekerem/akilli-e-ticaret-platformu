package com.eticaret.pattern.observer;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * OBSERVER deseni - Subject (yayıncı).
 * OrderService sipariş durumu değiştiğinde yalnızca publish() çağırır; stok, bildirim,
 * fatura gibi işlerden haberi yoktur. Yeni bir yan etki (ör. sadakat puanı) eklemek için
 * yeni bir OrderObserver yazmak yeterlidir, OrderService değişmez.
 */
@Component
public class OrderEventPublisher {

    private final List<OrderObserver> observers = new CopyOnWriteArrayList<>();

    public OrderEventPublisher(List<OrderObserver> initialObservers) {
        observers.addAll(initialObservers);
    }

    public void subscribe(OrderObserver observer) {
        observers.add(observer);
    }

    public void unsubscribe(OrderObserver observer) {
        observers.remove(observer);
    }

    public void publish(OrderEvent event) {
        observers.forEach(o -> o.onOrderEvent(event));
    }
}
