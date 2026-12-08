
package com.recoia.recoservice.dto;

import java.time.Instant;
import java.util.List;

public record RecommendationResponse(
        Long userId,
        int count,
        Instant generatedAt,
        List<RecommendedBook> recommendations
) {}