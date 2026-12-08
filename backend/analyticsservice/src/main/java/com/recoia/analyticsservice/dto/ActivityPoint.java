package com.recoia.analyticsservice.dto;

/** Activité d'une journée. {@code date} au format ISO (2026-12-08). Les jours sans événement valent 0. */
public record ActivityPoint(
        String date, long views,
        long recommendationsShown, long recommendationsAccepted, long recommendationsRejected) {
}
