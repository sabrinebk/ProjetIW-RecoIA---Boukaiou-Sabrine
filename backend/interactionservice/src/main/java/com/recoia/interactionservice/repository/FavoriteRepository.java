package com.recoia.interactionservice.repository;

import com.recoia.interactionservice.entity.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    Optional<Favorite> findByUserIdAndBookId(Long userId, Long bookId);
    List<Favorite> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserId(Long userId);
    List<Favorite> findByUserId(Long userId);
}
