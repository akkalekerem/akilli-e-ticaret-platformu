package com.eticaret.pattern;

import com.eticaret.pattern.payment.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentStrategyTest {

    private final PaymentStrategyFactory factory = new PaymentStrategyFactory(
            List.of(new CreditCardPayment(), new PayPalPayment(), new BankTransferPayment()));

    @Test
    void factoryReturnsMatchingStrategy() {
        for (PaymentMethod m : PaymentMethod.values()) {
            assertThat(factory.create(m).method()).isEqualTo(m);
        }
    }

    @Test
    void factoryRejectsUnregisteredMethod() {
        PaymentStrategyFactory onlyCard = new PaymentStrategyFactory(List.of(new CreditCardPayment()));
        assertThatThrownBy(() -> onlyCard.create(PaymentMethod.PAYPAL))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void eachStrategyChargesDifferently() {
        BigDecimal amount = new BigDecimal("1000.00");
        assertThat(factory.create(PaymentMethod.CREDIT_CARD).pay(amount).amountCharged())
                .isEqualByComparingTo("1000.00");
        assertThat(factory.create(PaymentMethod.PAYPAL).pay(amount).amountCharged())
                .isEqualByComparingTo("1020.00");
        assertThat(factory.create(PaymentMethod.BANK_TRANSFER).pay(amount).amountCharged())
                .isEqualByComparingTo("970.00");
    }

    @Test
    void creditCardFailsAboveLimit() {
        PaymentResult r = factory.create(PaymentMethod.CREDIT_CARD).pay(new BigDecimal("60000"));
        assertThat(r.success()).isFalse();
    }
}
