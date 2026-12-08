
package com.recoia.recoservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.recoia.recoservice.client.AIServiceClient;
import com.recoia.recoservice.client.InteractionServiceClient;
import com.recoia.recoservice.client.UserServiceClient;
import com.recoia.recoservice.dto.AIRecommendationRequest;
import com.recoia.recoservice.dto.AIRecommendationResponse;
import com.recoia.recoservice.dto.RecommendationResponse;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class RecommendationService {

    private final UserServiceClient userClient;
    private final InteractionServiceClient interactionClient;
    private final AIServiceClient aiClient;
    private final RecommendationHistoryService historyService;

    public RecommendationService(
            UserServiceClient userClient,
            InteractionServiceClient interactionClient,
            AIServiceClient aiClient,
            RecommendationHistoryService historyService) {

        this.userClient = userClient;
        this.interactionClient = interactionClient;
        this.aiClient = aiClient;
        this.historyService = historyService;
    }

    public RecommendationResponse generate(
            String token,
            Integer requestedLimit) {

        int limit = requestedLimit == null ? 10 : requestedLimit;

        // 1. Récupérer le profil étudiant.
        JsonNode profile = userClient.getMyProfile(token);

        Long userId = userClient.extractUserId(profile);

        List<String> interests =
                userClient.extractInterests(profile);

        List<String> languages =
                userClient.extractLanguages(profile);

        // 2. Récupérer les interactions.
        InteractionServiceClient.InteractionSignals signals =
                interactionClient.getSignals(token);

        // 3. Construire la requête Python.
        AIRecommendationRequest request =
                new AIRecommendationRequest(
                        userId.toString(),
                        signals.interactedBookIds(),
                        signals.likedBookIds(),
                        signals.rejectedBookIds(),
                        interests,
                        languages,
                        limit
                );

        // 4. Appeler le moteur IA.
        AIRecommendationResponse aiResponse =
                aiClient.recommend(request);

        // 5. Retourner les recommandations.
        RecommendationResponse response = new RecommendationResponse(
                userId,
                aiResponse.items() == null ? 0 : aiResponse.items().size(),
                Instant.now(),
                aiResponse.items() == null ? List.of() : aiResponse.items()
        );

        // Persiste chaque livre recommandé pour retrouver l'historique après reconnexion.
        historyService.save(response);
        return response;
    }

    public Object getAIStatus() {
        return aiClient.getModelStatus();
    }

    public List<RecommendationResponse> getHistory(String token) {
        JsonNode profile = userClient.getMyProfile(token);
        Long userId = userClient.extractUserId(profile);
        return historyService.history(userId);
    }
}