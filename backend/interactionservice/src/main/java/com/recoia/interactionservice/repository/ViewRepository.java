package com.recoia.interactionservice.repository;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*; import com.recoia.interactionservice.entity.View;
public interface ViewRepository extends JpaRepository<View,Long> { List<View> findByUserIdOrderByViewedAtDesc(Long userId); long countByUserId(Long userId); }
