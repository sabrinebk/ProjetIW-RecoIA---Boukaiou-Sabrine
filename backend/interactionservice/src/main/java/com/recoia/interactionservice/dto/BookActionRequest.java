package com.recoia.interactionservice.dto;
import jakarta.validation.constraints.NotNull; import jakarta.validation.constraints.Positive;
public record BookActionRequest(@NotNull @Positive Long bookId) {}
