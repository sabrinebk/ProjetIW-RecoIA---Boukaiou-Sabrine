package com.recoia.analyticsservice.service;

import com.recoia.analyticsservice.dto.ActivityPoint;
import com.recoia.analyticsservice.dto.BookStat;
import com.recoia.analyticsservice.dto.EventRequest;
import com.recoia.analyticsservice.dto.RecommendationStats;
import com.recoia.analyticsservice.entity.EventLog;
import com.recoia.analyticsservice.enums.EventType;
import com.recoia.analyticsservice.repository.ActivityRow;
import com.recoia.analyticsservice.repository.BookCount;
import com.recoia.analyticsservice.repository.EventLogRepository;
import com.recoia.analyticsservice.repository.TypeCount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AnalyticsServiceTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime NOW = LocalDateTime.parse("2026-12-08T10:00:00");

    private EventLogRepository repository;
    private AnalyticsService service;

    @BeforeEach
    void setUp() {
        repository = mock(EventLogRepository.class);
        service = new AnalyticsService(repository, CLOCK);
    }

    private static EventRequest request(String type, Long bookId, LocalDateTime occurredAt) {
        return new EventRequest(type, bookId, occurredAt);
    }

    private static TypeCount typeCount(EventType type, long total) {
        return new TypeCount() {
            public EventType getEventType() { return type; }
            public Long getTotal() { return total; }
        };
    }

    private static BookCount bookCount(long bookId, long total) {
        return new BookCount() {
            public Long getBookId() { return bookId; }
            public Long getTotal() { return total; }
        };
    }

    private static ActivityRow row(int y, int m, int d, EventType type, long total) {
        return new ActivityRow() {
            public Integer getYr() { return y; }
            public Integer getMo() { return m; }
            public Integer getDy() { return d; }
            public EventType getEventType() { return type; }
            public Long getTotal() { return total; }
        };
    }

    // ---------------------------------------------------------------- ingestion

    @Test
    void recordUsesTheJwtUserAndNowWhenNoDateIsGiven() {
        when(repository.save(any(EventLog.class))).thenAnswer(inv -> inv.getArgument(0));

        EventLog saved = service.record(7L, request("view", 12L, null));

        assertEquals(7L, saved.getUserId());
        assertEquals(EventType.VIEW, saved.getEventType());
        assertEquals(12L, saved.getBookId());
        assertEquals(NOW, saved.getOccurredAt());
        assertEquals(NOW, saved.getCreatedAt());
    }

    @Test
    void recordKeepsAPastOccurredAt() {
        when(repository.save(any(EventLog.class))).thenAnswer(inv -> inv.getArgument(0));
        LocalDateTime past = NOW.minusDays(2);
        assertEquals(past, service.record(7L, request("RECO_SHOWN", 1L, past)).getOccurredAt());
    }

    @Test
    void recordRejectsEventsFromTheFutureButToleratesSmallClockSkew() {
        when(repository.save(any(EventLog.class))).thenAnswer(inv -> inv.getArgument(0));
        assertDoesNotThrow(() -> service.record(7L, request("VIEW", 1L, NOW.plusMinutes(4))));
        assertThrows(IllegalArgumentException.class,
                () -> service.record(7L, request("VIEW", 1L, NOW.plusMinutes(10))));
    }

    @Test
    void eventTypeIsCaseInsensitiveAndUnknownTypesAreRejected() {
        assertEquals(EventType.RECO_REJECTED, EventType.parse(" reco-rejected "));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> EventType.parse("click"));
        assertTrue(ex.getMessage().contains("RECO_SHOWN"));
        assertThrows(IllegalArgumentException.class, () -> EventType.parse(" "));
        assertThrows(IllegalArgumentException.class, () -> EventType.parse(null));
        verifyNoInteractions(repository);
    }

    @Test
    void batchIsSavedInOneCall() {
        when(repository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        List<EventLog> saved = service.recordBatch(7L,
                List.of(request("VIEW", 1L, null), request("RECO_ACCEPTED", 2L, null)));
        assertEquals(2, saved.size());
        verify(repository).saveAll(any());
        verify(repository, never()).save(any());
    }

    @Test
    void batchIsAllOrNothing() {
        assertThrows(IllegalArgumentException.class, () -> service.recordBatch(7L,
                List.of(request("VIEW", 1L, null), request("nope", 2L, null))));
        verify(repository, never()).saveAll(any());
    }

    @Test
    void batchRejectsEmptyAndOversizedInput() {
        assertThrows(IllegalArgumentException.class, () -> service.recordBatch(7L, List.of()));
        assertThrows(IllegalArgumentException.class, () -> service.recordBatch(7L, null));
        List<EventRequest> tooMany = IntStream.rangeClosed(1, 501)
                .mapToObj(i -> request("VIEW", (long) i, null)).toList();
        assertThrows(IllegalArgumentException.class, () -> service.recordBatch(7L, tooMany));
        verify(repository, never()).saveAll(any());
    }

    // ---------------------------------------------------------------- dashboard

    @Test
    void recommendationStatsComputeRatesAmongDecidedAndShown() {
        when(repository.countGroupedByType(any(), any())).thenReturn(List.of(
                typeCount(EventType.RECO_SHOWN, 10),
                typeCount(EventType.RECO_ACCEPTED, 3),
                typeCount(EventType.RECO_REJECTED, 1),
                typeCount(EventType.VIEW, 99)));

        RecommendationStats stats = service.recommendationStats(service.range(null, null));

        assertEquals(10, stats.shown());
        assertEquals(3, stats.accepted());
        assertEquals(1, stats.rejected());
        assertEquals(0.75, stats.acceptanceRate(), 0.0001);
        assertEquals(0.25, stats.rejectionRate(), 0.0001);
        assertEquals(0.4, stats.feedbackRate(), 0.0001);
    }

    @Test
    void recommendationStatsAreZeroWithoutData() {
        when(repository.countGroupedByType(any(), any())).thenReturn(List.of());
        RecommendationStats stats = service.recommendationStats(service.range(null, null));
        assertEquals(0, stats.shown());
        assertEquals(0.0, stats.acceptanceRate());
        assertEquals(0.0, stats.rejectionRate());
        assertEquals(0.0, stats.feedbackRate());
    }

    @Test
    void feedbackRateIsCappedAtOne() {
        when(repository.countGroupedByType(any(), any())).thenReturn(List.of(
                typeCount(EventType.RECO_SHOWN, 2), typeCount(EventType.RECO_ACCEPTED, 5)));
        assertEquals(1.0, service.recommendationStats(service.range(null, null)).feedbackRate());
    }

    @Test
    void totalViewsComesFromTheViewCounter() {
        when(repository.countGroupedByType(any(), any())).thenReturn(List.of(typeCount(EventType.VIEW, 42)));
        assertEquals(42, service.totalViews(service.range(null, null)));
        when(repository.countGroupedByType(any(), any())).thenReturn(List.of());
        assertEquals(0, service.totalViews(service.range(null, null)));
    }

    @Test
    void mostViewedBooksUsesTheViewTypeAndDefaultLimit() {
        when(repository.topBooks(any(), any(), any(), any())).thenReturn(List.of(bookCount(5, 9), bookCount(2, 4)));

        List<BookStat> top = service.mostViewedBooks(service.range(null, null), service.normalizeLimit(null));

        assertEquals(List.of(new BookStat(5L, 9), new BookStat(2L, 4)), top);
        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).topBooks(eq(EventType.VIEW), any(), any(), page.capture());
        assertEquals(10, page.getValue().getPageSize());
    }

    @Test
    void mostRecommendedBooksUsesTheRecoShownType() {
        when(repository.topBooks(any(), any(), any(), any())).thenReturn(List.of());
        service.mostRecommendedBooks(service.range(null, null), 3);
        verify(repository).topBooks(eq(EventType.RECO_SHOWN), any(), any(), any());
    }

    @Test
    void limitMustBeBetween1And100() {
        assertEquals(10, service.normalizeLimit(null));
        assertEquals(100, service.normalizeLimit(100));
        assertThrows(IllegalArgumentException.class, () -> service.normalizeLimit(0));
        assertThrows(IllegalArgumentException.class, () -> service.normalizeLimit(101));
    }

    @Test
    void activityHasOnePointPerDayAndZeroFillsMissingDays() {
        when(repository.activityByDay(any(), any())).thenReturn(List.of(
                row(2026, 12, 6, EventType.VIEW, 4),
                row(2026, 12, 6, EventType.RECO_REJECTED, 1),
                row(2026, 12, 8, EventType.RECO_SHOWN, 2),
                row(2026, 12, 20, EventType.VIEW, 99))); // hors plage : ignoré

        List<ActivityPoint> points = service.activity(service.range("2026-12-06", "2026-12-08"));

        assertEquals(List.of(
                new ActivityPoint("2026-12-06", 4, 0, 0, 1),
                new ActivityPoint("2026-12-07", 0, 0, 0, 0),
                new ActivityPoint("2026-12-08", 0, 2, 0, 0)), points);
    }

    @Test
    void defaultActivityCovers30Days() {
        when(repository.activityByDay(any(), any())).thenReturn(List.of());
        List<ActivityPoint> points = service.activity(service.range(null, null));
        assertEquals(30, points.size());
        assertEquals("2026-11-09", points.get(0).date());
        assertEquals("2026-12-08", points.get(29).date());
    }
}
