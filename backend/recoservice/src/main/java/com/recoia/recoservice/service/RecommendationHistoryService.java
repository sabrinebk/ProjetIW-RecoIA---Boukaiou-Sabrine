package com.recoia.recoservice.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.recoia.recoservice.dto.RecommendedBook;
import com.recoia.recoservice.dto.RecommendationResponse;
import com.recoia.recoservice.entity.RecommendationHistory;
import com.recoia.recoservice.repository.RecommendationHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RecommendationHistoryService {
    private final RecommendationHistoryRepository repository;
    private final ObjectMapper mapper;

    public RecommendationHistoryService(RecommendationHistoryRepository repository, ObjectMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional
    public void save(RecommendationResponse response) {
        if (response == null || response.userId() == null || response.recommendations() == null) return;
        var rows = response.recommendations().stream()
            .map(book -> new RecommendationHistory(
                response.userId(), book.book_id(), book.title(),
                writeAuthors(book.authors()), book.score(), book.reason(),
                book.description(), book.cover_url(), book.language(), response.generatedAt()))
            .toList();
        repository.saveAll(rows);
    }

    @Transactional(readOnly = true)
    public List<RecommendationResponse> history(Long userId) {
        return repository.findTop100ByUserIdOrderByGeneratedAtDesc(userId).stream()
            .collect(java.util.stream.Collectors.groupingBy(
                RecommendationHistory::getGeneratedAt,
                java.util.LinkedHashMap::new,
                java.util.stream.Collectors.toList()))
            .entrySet().stream()
            .map(entry -> new RecommendationResponse(
                userId, entry.getValue().size(), entry.getKey(),
                entry.getValue().stream().map(row -> new RecommendedBook(
                    row.getBookId(), row.getTitle(), readAuthors(row.getAuthorsJson()),
                    row.getScore(), row.getReason(), row.getDescription(),
                    row.getCoverUrl(), row.getLanguage())).toList()))
            .toList();
    }

    private String writeAuthors(List<String> authors) {
        try { return mapper.writeValueAsString(authors == null ? List.of() : authors); }
        catch (Exception e) { return "[]"; }
    }

    private List<String> readAuthors(String json) {
        try { return mapper.readValue(json == null ? "[]" : json, new TypeReference<List<String>>() {}); }
        catch (Exception e) { return List.of(); }
    }
}
