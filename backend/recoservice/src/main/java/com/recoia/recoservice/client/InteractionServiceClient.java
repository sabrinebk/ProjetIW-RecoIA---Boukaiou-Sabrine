
package com.recoia.recoservice.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class InteractionServiceClient {

    private final RestClient restClient;

    public InteractionServiceClient(
            RestClient.Builder builder,
            @Value("${recoia.services.interaction-url}") String baseUrl) {

        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public InteractionSignals getSignals(String token) {

        JsonNode response = restClient.get()
                .uri("/api/v1/interactions/signals")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(JsonNode.class);

        Set<String> interacted = new LinkedHashSet<>();
        Set<String> liked = new LinkedHashSet<>();
        Set<String> rejected = new LinkedHashSet<>();

        if (response == null || !response.isArray()) {
            return new InteractionSignals(
                    List.of(), List.of(), List.of()
            );
        }

        for (JsonNode signal : response) {

            JsonNode bookIdNode = signal.get("bookId");

            if (bookIdNode == null || bookIdNode.isNull()) {
                continue;
            }

            String bookId = bookIdNode.asText();

            boolean viewed = signal.path("viewed").asBoolean(false);
            boolean rated = signal.path("rated").asBoolean(false);
            boolean favorite = signal.path("favorite").asBoolean(false);
            boolean excluded = signal.path("excluded").asBoolean(false);
            double score = signal.path("score").asDouble(0.0);

            if (viewed || rated) {
                interacted.add(bookId);
            }

            if (favorite || (rated && score > 0)) {
                liked.add(bookId);
            }

            if (excluded) {
                rejected.add(bookId);
            }
        }

        return new InteractionSignals(
                new ArrayList<>(interacted),
                new ArrayList<>(liked),
                new ArrayList<>(rejected)
        );
    }

    public record InteractionSignals(
            List<String> interactedBookIds,
            List<String> likedBookIds,
            List<String> rejectedBookIds
    ) {}
}