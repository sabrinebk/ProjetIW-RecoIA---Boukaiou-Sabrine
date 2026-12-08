package com.recoia.analyticsservice.entity;

import com.recoia.analyticsservice.enums.EventType;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** EVENT_LOG : un événement (vue, recommandation affichée / acceptée / rejetée). */
@Entity
@Table(name = "event_log", indexes = {
        @Index(name = "idx_event_time", columnList = "occurred_at"),
        @Index(name = "idx_event_type_time", columnList = "type,occurred_at"),
        @Index(name = "idx_event_book_type", columnList = "book_id,type")
})
public class EventLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "eventlog_id")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 32)
    private EventType eventType;

    // Identifiants externes : aucune clé étrangère vers les bases des autres services.
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "book_id", nullable = false)
    private Long bookId;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected EventLog() {
    }

    public EventLog(Long userId, EventType eventType, Long bookId, LocalDateTime occurredAt, LocalDateTime createdAt) {
        this.userId = userId;
        this.eventType = eventType;
        this.bookId = bookId;
        this.occurredAt = occurredAt;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public EventType getEventType() { return eventType; }
    public Long getUserId() { return userId; }
    public Long getBookId() { return bookId; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
