package com.recoia.recoservice.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "recommendation_history", indexes = {
    @Index(name = "idx_recommendation_user_generated", columnList = "user_id, generated_at")
})
public class RecommendationHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "book_id", nullable = false, length = 100)
    private String bookId;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String authorsJson;

    @Column(nullable = false)
    private double score;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "cover_url", length = 1000)
    private String coverUrl;

    @Column(length = 50)
    private String language;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;

    protected RecommendationHistory() {}

    public RecommendationHistory(Long userId, String bookId, String title, String authorsJson,
            double score, String reason, String description, String coverUrl, String language,
            Instant generatedAt) {
        this.userId = userId;
        this.bookId = bookId;
        this.title = title;
        this.authorsJson = authorsJson;
        this.score = score;
        this.reason = reason;
        this.description = description;
        this.coverUrl = coverUrl;
        this.language = language;
        this.generatedAt = generatedAt;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getBookId() { return bookId; }
    public String getTitle() { return title; }
    public String getAuthorsJson() { return authorsJson; }
    public double getScore() { return score; }
    public String getReason() { return reason; }
    public String getDescription() { return description; }
    public String getCoverUrl() { return coverUrl; }
    public String getLanguage() { return language; }
    public Instant getGeneratedAt() { return generatedAt; }
}
