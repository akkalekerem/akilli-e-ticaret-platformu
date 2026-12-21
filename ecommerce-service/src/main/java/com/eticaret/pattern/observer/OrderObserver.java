package com.eticaret.pattern.observer;

/** OBSERVER deseni - Sipariş olaylarını dinleyen her sınıf bu arayüzü uygular. */
public interface OrderObserver {

    void onOrderEvent(OrderEvent event);
}
