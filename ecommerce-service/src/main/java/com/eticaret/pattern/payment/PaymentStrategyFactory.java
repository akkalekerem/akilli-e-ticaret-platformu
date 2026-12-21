package com.eticaret.pattern.payment;

import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * FACTORY deseni - İstemcinin seçtiği PaymentMethod'a göre doğru PaymentStrategy nesnesini verir.
 * Hangi sınıfın kullanılacağı kararı tek bir yerde toplanır; servis katmanında
 * "if (method == PAYPAL) new PayPalPayment()" gibi kodlar olmaz.
 * Spring, PaymentStrategy uygulayan tüm @Component sınıflarını listeye otomatik ekler;
 * yeni bir strateji eklendiğinde bu sınıf da değişmez.
 */
@Component
public class PaymentStrategyFactory {

    private final Map<PaymentMethod, PaymentStrategy> strategies = new EnumMap<>(PaymentMethod.class);

    public PaymentStrategyFactory(List<PaymentStrategy> all) {
        all.forEach(s -> strategies.put(s.method(), s));
    }

    public PaymentStrategy create(PaymentMethod method) {
        PaymentStrategy strategy = strategies.get(method);
        if (strategy == null) {
            throw new IllegalArgumentException("Desteklenmeyen ödeme yöntemi: " + method);
        }
        return strategy;
    }
}
