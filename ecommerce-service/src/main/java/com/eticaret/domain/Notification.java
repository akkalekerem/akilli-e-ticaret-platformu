package com.eticaret.domain;

import jakarta.persistence.*;

import java.time.Instant;

/** Gönderilen bildirimlerin kaydı (demo sırasında görülebilsin diye saklanır). */
@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String recipient;

    private String message;

    private Instant sentAt = Instant.now();

    protected Notification() {
    }

    public Notification(String recipient, String message) {
        this.recipient = recipient;
        this.message = message;
    }

    public Long getId() { return id; }
    public String getRecipient() { return recipient; }
    public String getMessage() { return message; }
    public Instant getSentAt() { return sentAt; }
}
