package com.eticaret.pattern.observer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Ödeme alındığında fatura keser (demo: loglar). */
@Component
public class InvoiceObserver implements OrderObserver {

    private static final Logger log = LoggerFactory.getLogger(InvoiceObserver.class);

    @Override
    public void onOrderEvent(OrderEvent event) {
        if (event.type() == OrderEventType.PAID) {
            log.info("Fatura oluşturuldu: sipariş #{}, tutar {} TL",
                    event.order().getId(), event.order().getAmountCharged());
        }
    }
}
