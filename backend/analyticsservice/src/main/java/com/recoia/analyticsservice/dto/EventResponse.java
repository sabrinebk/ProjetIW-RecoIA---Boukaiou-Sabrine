package com.recoia.analyticsservice.dto;

import com.recoia.analyticsservice.enums.EventType;

import java.time.LocalDateTime;

public record EventResponse(Long eventId, EventType type, Long bookId, LocalDateTime occurredAt) {
}
