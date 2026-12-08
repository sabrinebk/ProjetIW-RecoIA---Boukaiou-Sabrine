package com.recoia.interactionservice.dto;

public record CategoryWeightSignal(
        Long categoryId,
        String categoryName,
        long searchCount,
        double score
) {}
