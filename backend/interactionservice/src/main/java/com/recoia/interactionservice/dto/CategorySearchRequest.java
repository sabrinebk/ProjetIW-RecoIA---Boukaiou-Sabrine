package com.recoia.interactionservice.dto;
import jakarta.validation.constraints.*;
public record CategorySearchRequest(@Positive Long categoryId,@NotBlank @Size(max=150) String categoryName) {}
