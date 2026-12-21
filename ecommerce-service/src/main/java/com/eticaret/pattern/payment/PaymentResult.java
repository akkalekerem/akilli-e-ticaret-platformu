package com.eticaret.pattern.payment;

import java.math.BigDecimal;

public record PaymentResult(boolean success, String transactionId, BigDecimal amountCharged, String message) {

    public static PaymentResult success(String transactionId, BigDecimal amountCharged, String message) {
        return new PaymentResult(true, transactionId, amountCharged, message);
    }

    public static PaymentResult failure(String message) {
        return new PaymentResult(false, null, BigDecimal.ZERO, message);
    }
}
