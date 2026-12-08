package com.recoia.recoservice.dto;

import java.util.List;

public record AIRecommendationRequest(
        String user_id,
        List<String> interacted_book_ids,
        List<String> liked_book_ids,
        List<String> rejected_book_ids,
        List<String> interests,
        List<String> preferred_languages,
        Integer limit
) {}