package com.recoia.interactionservice.dto;
import jakarta.validation.constraints.*;
public record CommentRequest(@NotNull @Positive Long bookId,@NotBlank @Size(max=2000) String content) {}
