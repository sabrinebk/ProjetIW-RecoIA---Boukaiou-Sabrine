package com.recoia.recoservice.repository;

import com.recoia.recoservice.entity.RecommendationHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecommendationHistoryRepository extends JpaRepository<RecommendationHistory, Long> {
    List<RecommendationHistory> findTop100ByUserIdOrderByGeneratedAtDesc(Long userId);
}
