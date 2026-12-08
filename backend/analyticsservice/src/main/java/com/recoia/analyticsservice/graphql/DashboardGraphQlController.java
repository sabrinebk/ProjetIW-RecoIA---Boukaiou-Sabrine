package com.recoia.analyticsservice.graphql;

import com.recoia.analyticsservice.dto.ActivityPoint;
import com.recoia.analyticsservice.dto.BookStat;
import com.recoia.analyticsservice.dto.DashboardView;
import com.recoia.analyticsservice.dto.RecommendationStats;
import com.recoia.analyticsservice.service.AnalyticsService;
import com.recoia.analyticsservice.service.TimeRange;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
public class DashboardGraphQlController {
    private final AnalyticsService service;

    public DashboardGraphQlController(AnalyticsService service) {
        this.service = service;
    }

    // ------------------------------------------------------------------ requêtes racine

    @QueryMapping
    public DashboardView dashboard(@Argument String from, @Argument String to, @Argument Integer limit) {
        return new DashboardView(service.range(from, to), service.normalizeLimit(limit));
    }

    @QueryMapping
    public List<BookStat> mostViewedBooks(@Argument String from, @Argument String to, @Argument Integer limit) {
        return service.mostViewedBooks(service.range(from, to), service.normalizeLimit(limit));
    }

    @QueryMapping
    public List<BookStat> mostRecommendedBooks(@Argument String from, @Argument String to, @Argument Integer limit) {
        return service.mostRecommendedBooks(service.range(from, to), service.normalizeLimit(limit));
    }

    @QueryMapping
    public RecommendationStats recommendationStats(@Argument String from, @Argument String to) {
        return service.recommendationStats(service.range(from, to));
    }

    @QueryMapping
    public List<ActivityPoint> activity(@Argument String from, @Argument String to) {
        return service.activity(service.range(from, to));
    }

    // ------------------------------------------------------------------ champs de Dashboard

    @SchemaMapping(typeName = "Dashboard")
    public String from(DashboardView dashboard) {
        return dashboard.range().from().toString();
    }

    @SchemaMapping(typeName = "Dashboard")
    public String to(DashboardView dashboard) {
        return dashboard.range().to().toString();
    }

    @SchemaMapping(typeName = "Dashboard")
    public long totalEvents(DashboardView dashboard) {
        return service.totalEvents(dashboard.range());
    }

    @SchemaMapping(typeName = "Dashboard")
    public long distinctUsers(DashboardView dashboard) {
        return service.distinctUsers(dashboard.range());
    }

    @SchemaMapping(typeName = "Dashboard")
    public long totalViews(DashboardView dashboard) {
        return service.totalViews(dashboard.range());
    }

    @SchemaMapping(typeName = "Dashboard")
    public List<BookStat> mostViewedBooks(DashboardView dashboard) {
        return service.mostViewedBooks(dashboard.range(), dashboard.limit());
    }

    @SchemaMapping(typeName = "Dashboard")
    public List<BookStat> mostRecommendedBooks(DashboardView dashboard) {
        return service.mostRecommendedBooks(dashboard.range(), dashboard.limit());
    }

    @SchemaMapping(typeName = "Dashboard")
    public RecommendationStats recommendationStats(DashboardView dashboard) {
        return service.recommendationStats(dashboard.range());
    }

    @SchemaMapping(typeName = "Dashboard")
    public List<ActivityPoint> activity(DashboardView dashboard) {
        return service.activity(dashboard.range());
    }
}
