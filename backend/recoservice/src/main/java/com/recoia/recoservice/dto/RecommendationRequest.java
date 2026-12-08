package com.recoia.recoservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record RecommendationRequest(
        @Min(1)
        @Max(50)
        Integer limit
) {
    public RecommendationRequest {
        if (limit == null) {
            limit = 10;
        }
    }
}