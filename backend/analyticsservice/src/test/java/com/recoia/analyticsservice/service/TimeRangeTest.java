package com.recoia.analyticsservice.service;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TimeRangeTest {
    // « maintenant » = 2026-12-08T10:00
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void defaultsToTheLast30CalendarDaysUntilNow() {
        TimeRange range = TimeRange.of(null, null, CLOCK);
        assertEquals(LocalDateTime.parse("2026-11-09T00:00:00"), range.from());
        assertEquals(LocalDateTime.parse("2026-12-08T10:00:00"), range.to());
    }

    @Test
    void aDateOnlyToIsInclusive() {
        TimeRange range = TimeRange.of("2026-12-06", "2026-12-08", CLOCK);
        assertEquals(LocalDateTime.parse("2026-12-06T00:00:00"), range.from());
        assertEquals(LocalDateTime.parse("2026-12-09T00:00:00"), range.to());
    }

    @Test
    void acceptsFullDateTimes() {
        TimeRange range = TimeRange.of("2026-12-01T08:30:00", "2026-12-02T09:45:00", CLOCK);
        assertEquals(LocalDateTime.parse("2026-12-01T08:30:00"), range.from());
        assertEquals(LocalDateTime.parse("2026-12-02T09:45:00"), range.to());
    }

    @Test
    void onlyToGiven_defaultsFromTo30DaysBeforeThatDay() {
        TimeRange range = TimeRange.of(null, "2026-12-31", CLOCK);
        assertEquals(LocalDateTime.parse("2026-12-02T00:00:00"), range.from());
        assertEquals(LocalDateTime.parse("2027-01-01T00:00:00"), range.to());
    }

    @Test
    void blankValuesAreTreatedAsMissing() {
        assertEquals(TimeRange.of(null, null, CLOCK), TimeRange.of(" ", "", CLOCK));
    }

    @Test
    void rejectsAnEmptyOrReversedRange() {
        assertThrows(IllegalArgumentException.class, () -> TimeRange.of("2026-12-08T10:00:00", "2026-12-08T10:00:00", CLOCK));
        assertThrows(IllegalArgumentException.class, () -> TimeRange.of("2026-12-09", "2026-12-01", CLOCK));
        assertThrows(IllegalArgumentException.class, () -> TimeRange.of("2027-01-01", null, CLOCK)); // futur
    }

    @Test
    void rejectsPeriodsLongerThan366Days() {
        assertThrows(IllegalArgumentException.class, () -> TimeRange.of("2025-01-01", "2026-12-08", CLOCK));
        TimeRange.of("2025-12-08", "2026-12-08", CLOCK); // 366 jours : accepté
    }

    @Test
    void rejectsInvalidDates() {
        IllegalArgumentException ex =
                assertThrows(IllegalArgumentException.class, () -> TimeRange.of("08/12/2026", null, CLOCK));
        assertEquals(true, ex.getMessage().contains("ISO-8601"));
    }
}
