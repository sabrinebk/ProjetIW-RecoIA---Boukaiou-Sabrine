package com.recoia.analyticsservice.controller;

import com.recoia.analyticsservice.dto.BatchEventRequest;
import com.recoia.analyticsservice.dto.EventRequest;
import com.recoia.analyticsservice.dto.EventResponse;
import com.recoia.analyticsservice.entity.EventLog;
import com.recoia.analyticsservice.service.AnalyticsService;
import com.recoia.analyticsservice.service.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Ingestion REST des événements (appelée par Interaction Service, Reco Service ou le frontend). */
@RestController
@RequestMapping({"/api/analytics", "/api/v1/analytics"})
public class EventController {
    private final AnalyticsService service;
    private final CurrentUserService currentUser;

    public EventController(AnalyticsService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping("/events")
    public ResponseEntity<EventResponse> ingest(@Valid @RequestBody EventRequest request) {
        EventLog saved = service.record(currentUser.requireUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved));
    }

    @PostMapping("/events/batch")
    public ResponseEntity<Map<String, Object>> ingestBatch(@Valid @RequestBody BatchEventRequest request) {
        int recorded = service.recordBatch(currentUser.requireUserId(), request.events()).size();
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("recorded", recorded));
    }

    private static EventResponse toResponse(EventLog event) {
        return new EventResponse(event.getId(), event.getEventType(), event.getBookId(), event.getOccurredAt());
    }
}
