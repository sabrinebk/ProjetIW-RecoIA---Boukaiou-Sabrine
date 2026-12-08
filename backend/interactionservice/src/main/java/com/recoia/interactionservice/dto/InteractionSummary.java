package com.recoia.interactionservice.dto;
public record InteractionSummary(Long userId,long views,long ratings,long favorites,long acceptedRecommendations,long rejectedRecommendations,long comments,double weightedScore) {}
