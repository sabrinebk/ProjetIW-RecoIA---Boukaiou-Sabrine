package com.recoia.analyticsservice.service;

import com.recoia.analyticsservice.dto.ActivityPoint;
import com.recoia.analyticsservice.dto.BookStat;
import com.recoia.analyticsservice.dto.EventRequest;
import com.recoia.analyticsservice.dto.RecommendationStats;
import com.recoia.analyticsservice.entity.EventLog;
import com.recoia.analyticsservice.enums.EventType;
import com.recoia.analyticsservice.repository.ActivityRow;
import com.recoia.analyticsservice.repository.EventLogRepository;
import com.recoia.analyticsservice.repository.TypeCount;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class AnalyticsService {
    static final int MAX_BATCH = 500;
    static final int DEFAULT_LIMIT = 10;
    static final int MAX_LIMIT = 100;
    private static final Duration MAX_FUTURE_SKEW = Duration.ofMinutes(5);

    private final EventLogRepository events;
    private final Clock clock;

    public AnalyticsService(EventLogRepository events, Clock clock) {
        this.events = events;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ ingestion

    @Transactional
    public EventLog record(Long userId, EventRequest request) {
        return events.save(toEntity(userId, request, LocalDateTime.now(clock)));
    }

    /** Tout ou rien : si un événement est invalide, aucun n'est enregistré. */
    @Transactional
    public List<EventLog> recordBatch(Long userId, List<EventRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new IllegalArgumentException("At least one event is required.");
        }
        if (requests.size() > MAX_BATCH) {
            throw new IllegalArgumentException("At most " + MAX_BATCH + " events are allowed per batch.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        List<EventLog> entities = new ArrayList<>(requests.size());
        for (EventRequest request : requests) {
            entities.add(toEntity(userId, request, now));
        }
        return events.saveAll(entities);
    }

    private EventLog toEntity(Long userId, EventRequest request, LocalDateTime now) {
        EventType type = EventType.parse(request.type());
        LocalDateTime occurredAt = request.occurredAt() == null ? now : request.occurredAt();
        if (occurredAt.isAfter(now.plus(MAX_FUTURE_SKEW))) {
            throw new IllegalArgumentException("occurredAt cannot be in the future.");
        }
        return new EventLog(userId, type, request.bookId(), occurredAt, now);
    }

    // ------------------------------------------------------------------ dashboard

    public TimeRange range(String from, String to) {
        return TimeRange.of(from, to, clock);
    }

    public int normalizeLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_LIMIT;
        }
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new IllegalArgumentException("limit must be between 1 and " + MAX_LIMIT + ".");
        }
        return limit;
    }

    @Transactional(readOnly = true)
    public long totalEvents(TimeRange range) {
        return events.countInRange(range.from(), range.to());
    }

    @Transactional(readOnly = true)
    public long distinctUsers(TimeRange range) {
        return events.countDistinctUsers(range.from(), range.to());
    }

    @Transactional(readOnly = true)
    public long totalViews(TimeRange range) {
        return countsByType(range).getOrDefault(EventType.VIEW, 0L);
    }

    @Transactional(readOnly = true)
    public List<BookStat> mostViewedBooks(TimeRange range, int limit) {
        return topBooks(EventType.VIEW, range, limit);
    }

    @Transactional(readOnly = true)
    public List<BookStat> mostRecommendedBooks(TimeRange range, int limit) {
        return topBooks(EventType.RECO_SHOWN, range, limit);
    }

    private List<BookStat> topBooks(EventType type, TimeRange range, int limit) {
        return events.topBooks(type, range.from(), range.to(), PageRequest.of(0, limit)).stream()
                .map(row -> new BookStat(row.getBookId(), row.getTotal()))
                .toList();
    }

    @Transactional(readOnly = true)
    public RecommendationStats recommendationStats(TimeRange range) {
        Map<EventType, Long> counts = countsByType(range);
        long shown = counts.getOrDefault(EventType.RECO_SHOWN, 0L);
        long accepted = counts.getOrDefault(EventType.RECO_ACCEPTED, 0L);
        long rejected = counts.getOrDefault(EventType.RECO_REJECTED, 0L);
        long decided = accepted + rejected;
        return new RecommendationStats(shown, accepted, rejected,
                ratio(accepted, decided), ratio(rejected, decided), Math.min(1.0, ratio(decided, shown)));
    }

    /** Une entrée par jour de la plage (jours sans événement = 0), du plus ancien au plus récent. */
    @Transactional(readOnly = true)
    public List<ActivityPoint> activity(TimeRange range) {
        LocalDate first = range.from().toLocalDate();
        LocalDate last = range.to().minusNanos(1).toLocalDate();
        // [vues, affichées, acceptées, rejetées]
        Map<LocalDate, long[]> byDay = new TreeMap<>();
        for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
            byDay.put(day, new long[4]);
        }
        for (ActivityRow row : events.activityByDay(range.from(), range.to())) {
            long[] counters = byDay.get(LocalDate.of(row.getYr(), row.getMo(), row.getDy()));
            if (counters == null || row.getEventType() == null) {
                continue;
            }
            counters[row.getEventType().ordinal()] += row.getTotal() == null ? 0 : row.getTotal();
        }
        return byDay.entrySet().stream()
                .map(e -> new ActivityPoint(e.getKey().toString(),
                        e.getValue()[0], e.getValue()[1], e.getValue()[2], e.getValue()[3]))
                .toList();
    }

    private Map<EventType, Long> countsByType(TimeRange range) {
        Map<EventType, Long> counts = new EnumMap<>(EventType.class);
        for (TypeCount row : events.countGroupedByType(range.from(), range.to())) {
            counts.merge(row.getEventType(), row.getTotal() == null ? 0L : row.getTotal(), Long::sum);
        }
        return counts;
    }

    private static double ratio(long part, long total) {
        if (total <= 0) {
            return 0.0;
        }
        return Math.round(part * 10000.0 / total) / 10000.0;
    }
}
