package com.recoia.interactionservice.dto;
import jakarta.validation.constraints.*;
public record RatingRequest(@NotNull @Positive Long bookId,@NotNull @Min(1) @Max(5) Integer stars) {}
