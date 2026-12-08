
package com.recoia.recoservice.controller;

import com.recoia.recoservice.dto.RecommendationRequest;
import com.recoia.recoservice.dto.RecommendationResponse;
import com.recoia.recoservice.service.RecommendationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/recommendations")
public class RecommendationController {

    private final RecommendationService service;

    public RecommendationController(RecommendationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<RecommendationResponse> recommend(
            @Valid @RequestBody(required = false)
            RecommendationRequest request,
            Authentication authentication) {

        String token = extractToken(authentication);

        Integer limit = request == null ? 10 : request.limit();

        RecommendationResponse response =
                service.generate(token, limit);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/ai-status")
    public ResponseEntity<Object> aiStatus() {
        return ResponseEntity.ok(service.getAIStatus());
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "recoservice"
        ));
    }

    private String extractToken(Authentication authentication) {

        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)) {
            throw new IllegalStateException(
                    "Authentification JWT requise."
            );
        }

        return jwtAuth.getToken().getTokenValue();
    }
}