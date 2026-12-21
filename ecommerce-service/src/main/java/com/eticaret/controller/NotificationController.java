package com.eticaret.controller;

import com.eticaret.domain.Notification;
import com.eticaret.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Observer deseninin çalıştığını demoda göstermek için: gönderilen bildirimler. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<Notification> list(@RequestParam(required = false) String recipient) {
        return notificationService.find(recipient);
    }
}
