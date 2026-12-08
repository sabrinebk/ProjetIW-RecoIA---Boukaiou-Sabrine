package com.recoia.interactionservice.repository;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*; import com.recoia.interactionservice.entity.BookComment;
public interface BookCommentRepository extends JpaRepository<BookComment,Long> { List<BookComment> findByBookIdOrderByCreatedAtDesc(Long bookId); Optional<BookComment> findByIdAndUserId(Long id, Long userId); List<BookComment> findByUserIdOrderByCreatedAtDesc(Long userId); long countByUserId(Long userId); }
