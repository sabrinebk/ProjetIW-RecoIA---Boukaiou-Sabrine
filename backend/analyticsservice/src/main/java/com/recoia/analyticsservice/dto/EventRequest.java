package com.recoia.analyticsservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

/**
 * Événement à enregistrer. Le {@code userId} n'est jamais dans le corps : il vient du JWT.
 * {@code type} : VIEW, RECO_SHOWN, RECO_ACCEPTED ou RECO_REJECTED (casse libre).
 * {@code occurredAt} est optionnel (maintenant par défaut).
 */
public record EventRequest(
        @NotBlank(message = "type is required") String type,
        @NotNull @Positive Long bookId,
        LocalDateTime occurredAt) {
}
