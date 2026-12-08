package com.recoia.interactionservice.dto;
import java.time.LocalDateTime;
public record RatingResponse(Long ratingId,Long userId,Long bookId,Integer stars,LocalDateTime ratedAt) {}
