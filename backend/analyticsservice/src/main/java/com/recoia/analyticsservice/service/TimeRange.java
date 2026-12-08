package com.recoia.analyticsservice.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * Plage de temps [from, to[ d'une requête du dashboard.
 * <ul>
 *   <li>Dates acceptées : {@code 2026-12-01} ou {@code 2026-12-01T10:30:00}.</li>
 *   <li>{@code to} sans heure est <b>inclusif</b> (le jour entier est compté).</li>
 *   <li>Par défaut : les 30 derniers jours (aujourd'hui compris). Maximum : 366 jours.</li>
 * </ul>
 */
public record TimeRange(LocalDateTime from, LocalDateTime to) {
    public static final int DEFAULT_DAYS = 30;
    public static final long MAX_DAYS = 366;

    public static TimeRange of(String from, String to, Clock clock) {
        LocalDateTime end = isBlank(to) ? LocalDateTime.now(clock) : parse(to, true);
        LocalDateTime start;
        if (isBlank(from)) {
            LocalDate lastDay = end.minusNanos(1).toLocalDate();
            start = lastDay.minusDays(DEFAULT_DAYS - 1L).atStartOfDay();
        } else {
            start = parse(from, false);
        }
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("'from' must be before 'to'.");
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_DAYS) {
            throw new IllegalArgumentException("The period cannot exceed " + MAX_DAYS + " days.");
        }
        return new TimeRange(start, end);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static LocalDateTime parse(String raw, boolean endBoundary) {
        String value = raw.trim();
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException ignored) {
            // essayer une date simple
        }
        try {
            LocalDate date = LocalDate.parse(value);
            return endBoundary ? date.plusDays(1).atStartOfDay() : date.atStartOfDay();
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Invalid date '" + raw + "'. Use ISO-8601: 2026-12-01 or 2026-12-01T10:30:00.");
        }
    }
}
