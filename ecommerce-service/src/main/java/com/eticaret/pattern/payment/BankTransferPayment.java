package com.eticaret.pattern.payment;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/** Havale/EFT: %3 indirim uygulanır. */
@Component
public class BankTransferPayment implements PaymentStrategy {

    static final BigDecimal DISCOUNT_RATE = new BigDecimal("0.03");

    @Override
    public PaymentMethod method() {
        return PaymentMethod.BANK_TRANSFER;
    }

    @Override
    public PaymentResult pay(BigDecimal amount) {
        BigDecimal charged = amount.subtract(amount.multiply(DISCOUNT_RATE)).setScale(2, RoundingMode.HALF_UP);
        return PaymentResult.success("BT-" + UUID.randomUUID(), charged, "Havale ile ödendi (%3 indirim)");
    }
}
