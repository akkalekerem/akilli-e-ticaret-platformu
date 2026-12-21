package com.eticaret.pattern.observer;

import com.eticaret.domain.Notification;
import com.eticaret.domain.Order;
import com.eticaret.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Her durum değişikliğinde müşteriye bildirim gönderir (demo: veritabanına kaydeder ve loglar). */
@Component
public class NotificationObserver implements OrderObserver {

    private static final Logger log = LoggerFactory.getLogger(NotificationObserver.class);

    private final NotificationRepository notificationRepository;

    public NotificationObserver(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public void onOrderEvent(OrderEvent event) {
        Order order = event.order();
        String message = switch (event.type()) {
            case CREATED -> "#" + order.getId() + " numaralı siparişiniz alındı. Tutar: " + order.getTotalAmount() + " TL";
            case PAID -> "#" + order.getId() + " numaralı siparişinizin ödemesi alındı.";
            case SHIPPED -> "#" + order.getId() + " numaralı siparişiniz kargoya verildi.";
            case DELIVERED -> "#" + order.getId() + " numaralı siparişiniz teslim edildi.";
            case CANCELLED -> "#" + order.getId() + " numaralı siparişiniz iptal edildi.";
        };
        String recipient = order.getCustomer().getEmail();
        notificationRepository.save(new Notification(recipient, message));
        log.info("Bildirim -> {}: {}", recipient, message);
    }
}
