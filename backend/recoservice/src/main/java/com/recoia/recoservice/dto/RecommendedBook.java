
package com.recoia.recoservice.dto;

import java.util.List;

public record RecommendedBook(
        String book_id,
        String title,
        List<String> authors,
        double score,
        String reason,
        String description,
        String cover_url,
        String language
) {}