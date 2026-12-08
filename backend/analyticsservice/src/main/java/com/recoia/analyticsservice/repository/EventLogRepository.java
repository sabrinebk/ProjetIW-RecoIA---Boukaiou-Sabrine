package com.recoia.analyticsservice.repository;

import com.recoia.analyticsservice.entity.EventLog;
import com.recoia.analyticsservice.enums.EventType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/** Toutes les agrégations sont faites par MySQL sur la plage [from, to[. */
public interface EventLogRepository extends JpaRepository<EventLog, Long> {

    @Query("select count(e) from EventLog e where e.occurredAt >= :from and e.occurredAt < :to")
    long countInRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select count(distinct e.userId) from EventLog e where e.occurredAt >= :from and e.occurredAt < :to")
    long countDistinctUsers(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select e.eventType as eventType, count(e) as total from EventLog e "
            + "where e.occurredAt >= :from and e.occurredAt < :to group by e.eventType")
    List<TypeCount> countGroupedByType(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select e.bookId as bookId, count(e) as total from EventLog e "
            + "where e.eventType = :type and e.occurredAt >= :from and e.occurredAt < :to "
            + "group by e.bookId order by count(e) desc, e.bookId asc")
    List<BookCount> topBooks(@Param("type") EventType type,
                             @Param("from") LocalDateTime from,
                             @Param("to") LocalDateTime to,
                             Pageable pageable);

    @Query("select year(e.occurredAt) as yr, month(e.occurredAt) as mo, day(e.occurredAt) as dy, "
            + "e.eventType as eventType, count(e) as total from EventLog e "
            + "where e.occurredAt >= :from and e.occurredAt < :to "
            + "group by year(e.occurredAt), month(e.occurredAt), day(e.occurredAt), e.eventType")
    List<ActivityRow> activityByDay(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
