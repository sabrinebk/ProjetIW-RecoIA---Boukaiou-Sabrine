package com.recoia.interactionservice.repository;

import com.recoia.interactionservice.entity.Interaction;
import com.recoia.interactionservice.enums.InteractionType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InteractionRepository extends JpaRepository<Interaction, Long> {
    List<Interaction> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Interaction> findByUserIdAndBookIdOrderByCreatedAtDesc(Long userId, Long bookId);

    long deleteByUserIdAndBookIdAndType(Long userId, Long bookId, InteractionType type);
}
