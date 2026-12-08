package com.recoia.interactionservice.repository;

import com.recoia.interactionservice.entity.RecommendationFeedback;
import com.recoia.interactionservice.enums.FeedbackVerdict;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecommendationFeedbackRepository extends JpaRepository<RecommendationFeedback, Long> {
    Optional<RecommendationFeedback> findByUserIdAndRecommendationId(Long userId, Long recommendationId);
    List<RecommendationFeedback> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserIdAndVerdict(Long userId, FeedbackVerdict verdict);
    boolean existsByUserIdAndBookIdAndVerdict(Long userId, Long bookId, FeedbackVerdict verdict);
}
