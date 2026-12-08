package com.recoia.interactionservice.repository;

import com.recoia.interactionservice.entity.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, Long> {
    Optional<Rating> findByUserIdAndBookId(Long userId, Long bookId);

    List<Rating> findByUserIdOrderByRatedAtDesc(Long userId);

    long countByUserId(Long userId);

    @Query("select r.bookId as bookId, avg(r.stars) as average, count(r) as total "
            + "from Rating r where r.bookId in :bookIds group by r.bookId")
    List<RatingAggregate> aggregateByBookIds(@Param("bookIds") Collection<Long> bookIds);
}
