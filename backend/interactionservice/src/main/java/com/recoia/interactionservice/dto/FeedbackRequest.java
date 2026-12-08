package com.recoia.interactionservice.dto;
import jakarta.validation.constraints.NotNull; import jakarta.validation.constraints.Positive; import com.recoia.interactionservice.enums.FeedbackVerdict;
public record FeedbackRequest(@NotNull @Positive Long bookId,@NotNull @Positive Long recommendationId,@NotNull FeedbackVerdict verdict) {}
