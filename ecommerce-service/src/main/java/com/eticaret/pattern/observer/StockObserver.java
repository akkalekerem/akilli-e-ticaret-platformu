package com.eticaret.pattern.observer;

import com.eticaret.domain.OrderItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** İptal edilen siparişin ürünlerini stoğa geri ekler. */
@Component
public class StockObserver implements OrderObserver {

    private static final Logger log = LoggerFactory.getLogger(StockObserver.class);

    @Override
    public void onOrderEvent(OrderEvent event) {
        if (event.type() != OrderEventType.CANCELLED) {
            return;
        }
        for (OrderItem item : event.order().getItems()) {
            item.getProduct().increaseStock(item.getQuantity());
            log.info("Stok iade edildi: {} +{}", item.getProduct().getName(), item.getQuantity());
        }
    }
}
