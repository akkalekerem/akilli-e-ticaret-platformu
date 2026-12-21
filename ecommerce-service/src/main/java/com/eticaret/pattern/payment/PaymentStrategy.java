package com.eticaret.pattern.payment;

import java.math.BigDecimal;

/**
 * STRATEGY deseni - Her ödeme yöntemi aynı arayüzü uygular.
 * OrderService hangi yöntemin kullanıldığını bilmez; yalnızca pay() çağırır.
 * Yeni bir yöntem (ör. kripto) eklemek için yeni bir sınıf yazmak yeterlidir,
 * mevcut kod değişmez (Open/Closed Principle).
 */
public interface PaymentStrategy {

    PaymentMethod method();

    PaymentResult pay(BigDecimal amount);
}
