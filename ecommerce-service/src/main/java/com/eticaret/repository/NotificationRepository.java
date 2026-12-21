package com.eticaret.repository;

import com.eticaret.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientOrderBySentAtDesc(String recipient);
}
