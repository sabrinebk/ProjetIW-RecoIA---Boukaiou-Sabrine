package com.recoia.analyticsservice.dto;

import com.recoia.analyticsservice.service.TimeRange;

/** Contexte du dashboard : chaque champ GraphQL demandé n'est calculé que s'il est demandé. */
public record DashboardView(TimeRange range, int limit) {
}
