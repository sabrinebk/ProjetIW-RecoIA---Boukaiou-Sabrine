package com.recoia.analyticsservice.dto;

/**
 * acceptanceRate / rejectionRate : parmi les recommandations ayant reçu un retour (acceptées + rejetées).
 * feedbackRate : part des recommandations affichées qui ont reçu un retour (plafonnée à 1).
 */
public record RecommendationStats(
        long shown, long accepted, long rejected,
        double acceptanceRate, double rejectionRate, double feedbackRate) {
}
