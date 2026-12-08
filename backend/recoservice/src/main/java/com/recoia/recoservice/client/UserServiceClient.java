
package com.recoia.recoservice.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

@Component
public class UserServiceClient {

    private final RestClient restClient;

    public UserServiceClient(
            RestClient.Builder builder,
            @Value("${recoia.services.user-url}") String baseUrl) {

        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public JsonNode getMyProfile(String token) {
        return restClient.get()
                .uri("/api/users/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(JsonNode.class);
    }

    public Long extractUserId(JsonNode profile) {
        if (profile == null) {
            throw new IllegalStateException("Le profil étudiant est vide.");
        }

        JsonNode id = firstPresent(profile, "id", "userId", "user_id");

        if (id == null || id.isNull()) {
            throw new IllegalStateException(
                    "Impossible de récupérer l'identifiant de l'étudiant."
            );
        }

        return id.asLong();
    }

    public List<String> extractInterests(JsonNode profile) {
        JsonNode interests = firstPresent(profile, "interests");

        if (interests == null || !interests.isArray()) {
            return List.of();
        }

        List<String> result = new ArrayList<>();

        interests.forEach(value -> {
            if (value.isTextual() && !value.asText().isBlank()) {
                result.add(value.asText());
            } else if (value.isObject()) {
                JsonNode name = firstPresent(value, "name", "interest", "label");
                if (name != null && !name.asText().isBlank()) {
                    result.add(name.asText());
                }
            }
        });

        return result;
    }

    public List<String> extractLanguages(JsonNode profile) {
        JsonNode languages = firstPresent(
                profile,
                "preferredLanguages",
                "preferred_languages",
                "preferredLanguage",
                "language"
        );

        if (languages == null || languages.isNull()) {
            return List.of();
        }

        if (languages.isArray()) {
            List<String> result = new ArrayList<>();
            languages.forEach(value -> {
                if (value.isTextual() && !value.asText().isBlank()) {
                    result.add(value.asText());
                }
            });
            return result;
        }

        if (languages.isTextual() && !languages.asText().isBlank()) {
            return List.of(languages.asText());
        }

        return List.of();
    }

    private JsonNode firstPresent(JsonNode node, String... names) {
        for (String name : names) {
            JsonNode value = node.get(name);
            if (value != null && !value.isNull()) {
                return value;
            }
        }
        return null;
    }
}