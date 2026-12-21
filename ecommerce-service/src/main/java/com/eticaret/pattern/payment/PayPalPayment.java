package com.eticaret.pattern.payment;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/** PayPal: tutara %2 hizmet bedeli eklenir. */
@Component
public class PayPalPayment implements PaymentStrategy {

    static final BigDecimal FEE_RATE = new BigDecimal("0.02");

    @Override
    public PaymentMethod method() {
        return PaymentMethod.PAYPAL;
    }

    @Override
    public PaymentResult pay(BigDecimal amount) {
        BigDecimal charged = amount.add(amount.multiply(FEE_RATE)).setScale(2, RoundingMode.HALF_UP);
        return PaymentResult.success("PP-" + UUID.randomUUID(), charged, "PayPal ile ödendi (%2 hizmet bedeli)");
    }
}
