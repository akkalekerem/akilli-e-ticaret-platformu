package com.eticaret.dto;

import com.eticaret.pattern.payment.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public record PayOrderRequest(@NotNull PaymentMethod method) {
}
