package com.recoia.analyticsservice.dto;

/** Un livre et son nombre d'événements. Les titres vivent dans Book Service : le client les récupère via le catalogue. */
public record BookStat(Long bookId, long count) {
}
