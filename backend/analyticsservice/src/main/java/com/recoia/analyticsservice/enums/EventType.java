package com.recoia.analyticsservice.enums;

import java.util.Locale;

/** Types d'événements de la table EVENT_LOG (fiche de projet). */
public enum EventType {
    VIEW,
    RECO_SHOWN,
    RECO_ACCEPTED,
    RECO_REJECTED;

    /** Accepte "view", "VIEW", "reco-shown"… et refuse tout le reste avec un message clair. */
    public static EventType parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Event type is required.");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Unknown event type '" + raw + "'. Allowed: VIEW, RECO_SHOWN, RECO_ACCEPTED, RECO_REJECTED.");
        }
    }
}
