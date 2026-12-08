
package com.recoia.recoservice.dto;

import java.util.List;

public record AIRecommendationResponse(
        String user_id,
        int count,
        List<RecommendedBook> items
) {}