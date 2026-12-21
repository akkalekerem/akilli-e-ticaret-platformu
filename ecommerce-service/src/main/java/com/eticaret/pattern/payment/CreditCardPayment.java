package com.eticaret.pattern.payment;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/** Kredi kartı: komisyonsuz, ancak tek seferde en fazla 50.000 TL çekilebilir (demo kuralı). */
@Component
public class CreditCardPayment implements PaymentStrategy {

    static final BigDecimal LIMIT = new BigDecimal("50000");

    @Override
    public PaymentMethod method() {
        return PaymentMethod.CREDIT_CARD;
    }

    @Override
    public PaymentResult pay(BigDecimal amount) {
        if (amount.compareTo(LIMIT) > 0) {
            return PaymentResult.failure("Kredi kartı limiti aşıldı (limit " + LIMIT + " TL)");
        }
        return PaymentResult.success("CC-" + UUID.randomUUID(), amount, "Kredi kartından çekildi");
    }
}
