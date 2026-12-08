
package com.recoia.recoservice.dto;

import java.time.Instant;

public record RecommendationError(
        Instant timestamp,
        int status,
        String error,
        String message
) {}