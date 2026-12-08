
package com.recoia.recoservice.client;

import com.recoia.recoservice.dto.AIRecommendationRequest;
import com.recoia.recoservice.dto.AIRecommendationResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AIServiceClient {

    private final RestClient restClient;

    public AIServiceClient(
            RestClient.Builder builder,
            @Value("${recoia.services.ai-url}") String baseUrl) {

        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public AIRecommendationResponse recommend(
            AIRecommendationRequest request) {

        AIRecommendationResponse response = restClient.post()
                .uri("/api/v1/recommendations")
                .body(request)
                .retrieve()
                .body(AIRecommendationResponse.class);

        if (response == null) {
            throw new IllegalStateException(
                    "Le service IA a retourné une réponse vide."
            );
        }

        return response;
    }

    public Object getModelStatus() {
        return restClient.get()
                .uri("/api/v1/model/status")
                .retrieve()
                .body(Object.class);
    }
}