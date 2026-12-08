package com.recoia.interactionservice.controller;

import com.recoia.interactionservice.dto.*;
import com.recoia.interactionservice.entity.*;
import com.recoia.interactionservice.service.CurrentUserService;
import com.recoia.interactionservice.service.InteractionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Validated
@RequestMapping({"/api/interactions", "/api/v1/interactions"})
public class InteractionController {
    private final InteractionService service;
    private final CurrentUserService currentUser;

    public InteractionController(InteractionService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping("/views")
    public ResponseEntity<Map<String, Object>> recordView(@Valid @RequestBody BookActionRequest request) {
        View view = service.recordView(currentUser.requireUserId(), request.bookId());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "viewId", view.getId(), "bookId", view.getBookId(), "viewedAt", view.getViewedAt()));
    }

    @GetMapping("/views")
    public List<View> myViews() {
        return service.views(currentUser.requireUserId());
    }

    @PostMapping("/ratings")
    public ResponseEntity<RatingResponse> rate(@Valid @RequestBody RatingRequest request) {
        return ResponseEntity.ok(service.rate(currentUser.requireUserId(), request.bookId(), request.stars()));
    }

    @GetMapping("/ratings")
    public List<Rating> myRatings() {
        return service.ratings(currentUser.requireUserId());
    }

    @DeleteMapping("/ratings/{bookId}")
    public ResponseEntity<Void> deleteRating(@PathVariable @Positive Long bookId) {
        service.removeRating(currentUser.requireUserId(), bookId);
        return ResponseEntity.noContent().build();
    }

    /** Public. Ex. : GET /api/v1/interactions/books/rating-summaries?ids=1,2,3 (max 200). */
    @GetMapping("/books/rating-summaries")
    public List<BookRatingSummary> ratingSummaries(@RequestParam List<Long> ids) {
        return service.ratingSummaries(ids);
    }

    @GetMapping("/books/{bookId}/rating-summary")
    public BookRatingSummary ratingSummary(@PathVariable @Positive Long bookId) {
        return service.ratingSummary(bookId);
    }

    @PostMapping("/favorites")
    public ResponseEntity<Map<String, Object>> addFavorite(@Valid @RequestBody BookActionRequest request) {
        Favorite favorite = service.addFavorite(currentUser.requireUserId(), request.bookId());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "favoriteId", favorite.getId(), "bookId", favorite.getBookId(), "createdAt", favorite.getCreatedAt()));
    }

    @GetMapping("/favorites")
    public List<Favorite> myFavorites() {
        return service.favorites(currentUser.requireUserId());
    }

    @DeleteMapping("/favorites/{bookId}")
    public ResponseEntity<Void> removeFavorite(@PathVariable @Positive Long bookId) {
        service.removeFavorite(currentUser.requireUserId(), bookId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/recommendation-feedback")
    public ResponseEntity<RecommendationFeedback> recommendationFeedback(@Valid @RequestBody FeedbackRequest request) {
        RecommendationFeedback feedback = service.feedback(currentUser.requireUserId(), request.bookId(),
                request.recommendationId(), request.verdict());
        return ResponseEntity.status(HttpStatus.CREATED).body(feedback);
    }

    @GetMapping("/recommendation-feedback")
    public List<RecommendationFeedback> myFeedback() {
        return service.feedbacks(currentUser.requireUserId());
    }

    @PostMapping("/category-searches")
    public ResponseEntity<Map<String, Object>> categorySearch(@Valid @RequestBody CategorySearchRequest request) {
        Interaction interaction = service.recordCategorySearch(currentUser.requireUserId(),
                request.categoryId(), request.categoryName());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "interactionId", interaction.getId(),
                "categoryId", interaction.getCategoryId() == null ? 0L : interaction.getCategoryId(),
                "categoryName", interaction.getCategoryName(), "weight", 0.5));
    }

    @GetMapping("/summary")
    public InteractionSummary summary() {
        return service.summary(currentUser.requireUserId());
    }

    @GetMapping("/signals")
    public List<WeightSignal> signals() {
        return service.signals(currentUser.requireUserId());
    }

    @GetMapping("/category-signals")
    public List<CategoryWeightSignal> categorySignals() {
        return service.categorySignals(currentUser.requireUserId());
    }
}
