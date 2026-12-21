package com.eticaret.service;

import com.eticaret.domain.Notification;
import com.eticaret.repository.NotificationRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public List<Notification> find(String recipient) {
        if (recipient != null && !recipient.isBlank()) {
            return notificationRepository.findByRecipientOrderBySentAtDesc(recipient);
        }
        return notificationRepository.findAll(Sort.by(Sort.Direction.DESC, "sentAt"));
    }
}
