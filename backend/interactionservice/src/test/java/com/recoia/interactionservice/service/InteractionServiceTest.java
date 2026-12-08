package com.recoia.interactionservice.service;

import com.recoia.interactionservice.dto.BookRatingSummary;
import com.recoia.interactionservice.dto.CategoryWeightSignal;
import com.recoia.interactionservice.dto.InteractionSummary;
import com.recoia.interactionservice.dto.RatingResponse;
import com.recoia.interactionservice.dto.WeightSignal;
import com.recoia.interactionservice.entity.BookComment;
import com.recoia.interactionservice.entity.Favorite;
import com.recoia.interactionservice.entity.Interaction;
import com.recoia.interactionservice.entity.Rating;
import com.recoia.interactionservice.enums.FeedbackVerdict;
import com.recoia.interactionservice.enums.InteractionType;
import com.recoia.interactionservice.exception.ResourceNotFoundException;
import com.recoia.interactionservice.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class InteractionServiceTest {
    private ViewRepository views;
    private RatingRepository ratings;
    private FavoriteRepository favorites;
    private RecommendationFeedbackRepository feedbacks;
    private InteractionRepository interactions;
    private BookCommentRepository comments;
    private InteractionService service;

    @BeforeEach
    void setUp() {
        views = mock(ViewRepository.class);
        ratings = mock(RatingRepository.class);
        favorites = mock(FavoriteRepository.class);
        feedbacks = mock(RecommendationFeedbackRepository.class);
        interactions = mock(InteractionRepository.class);
        comments = mock(BookCommentRepository.class);
        service = new InteractionService(views, ratings, favorites, feedbacks, interactions, comments);
    }

    private static Interaction interaction(Long bookId, InteractionType type, Integer rating, Long recoId) {
        return new Interaction(7L, bookId, null, null, type, rating, recoId);
    }

    private static Interaction categorySearch(Long categoryId, String name) {
        return new Interaction(7L, null, categoryId, name, InteractionType.CATEGORY_SEARCH, null, null);
    }

    private void history(Interaction... items) {
        when(interactions.findByUserIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(items));
        when(favorites.findByUserId(7L)).thenReturn(List.of());
    }

    // ---------------------------------------------------------------- pondérations

    @Test
    void weightedScoreCountsRepeatedViewsOnceAndUsesLatestRating() {
        history(interaction(12L, InteractionType.RATING, 4, null),
                interaction(12L, InteractionType.VIEW, null, null),
                interaction(12L, InteractionType.VIEW, null, null));
        assertEquals(4.0, service.weightedScore(7L), 0.0001); // +1 vue, +3 note 4
    }

    @Test
    void ratingWeightsFollowTheProjectSheet() {
        // 5/4/3/2/1 -> +5/+3/0/-2/-3
        int[] stars = {5, 4, 3, 2, 1};
        double[] expected = {5, 3, 0, -2, -3};
        for (int i = 0; i < stars.length; i++) {
            history(interaction(12L, InteractionType.RATING, stars[i], null));
            assertEquals(expected[i], service.signals(7L).get(0).score(), 0.0001, "note " + stars[i]);
        }
    }

    @Test
    void favoriteIsWorthThreeWhileItIsStillAFavorite() {
        history(interaction(12L, InteractionType.FAVORITE_ADDED, null, null));
        when(favorites.findByUserId(7L)).thenReturn(List.of(new Favorite(7L, 12L)));
        assertEquals(3.0, service.signals(7L).get(0).score(), 0.0001);

        // favori retiré : plus de signal positif
        when(favorites.findByUserId(7L)).thenReturn(List.of());
        assertEquals(0.0, service.signals(7L).get(0).score(), 0.0001);
    }

    @Test
    void acceptedRecommendationIsWorthTwo() {
        history(interaction(12L, InteractionType.RECO_ACCEPTED, null, 90L));
        WeightSignal signal = service.signals(7L).get(0);
        assertEquals(2.0, signal.score(), 0.0001);
        assertFalse(signal.excluded());
    }

    @Test
    void rejectedBookIsMarkedExcludedAndNegativeSignalsAreApplied() {
        history(interaction(12L, InteractionType.RECO_REJECTED, null, 90L),
                interaction(12L, InteractionType.VIEW, null, null));
        WeightSignal signal = service.signals(7L).get(0);
        assertTrue(signal.excluded());
        assertEquals(-1.0, signal.score(), 0.0001); // +1 vue, -2 rejet
    }

    @Test
    void excludedBooksAreSortedLast() {
        history(interaction(1L, InteractionType.RECO_REJECTED, null, 90L),
                interaction(2L, InteractionType.VIEW, null, null));
        List<WeightSignal> signals = service.signals(7L);
        assertEquals(2L, signals.get(0).bookId());
        assertEquals(1L, signals.get(1).bookId());
    }

    @Test
    void categorySearchesAreHalfAPointEachAndGroupedByCategory() {
        history(categorySearch(3L, "Fantasy"), categorySearch(3L, "Fantasy"), categorySearch(null, " Fiction "));
        List<CategoryWeightSignal> signals = service.categorySignals(7L);
        assertEquals(2, signals.size());
        assertEquals(2L, signals.get(0).searchCount());
        assertEquals(1.0, signals.get(0).score(), 0.0001);
        assertEquals(0.5, signals.get(1).score(), 0.0001);
        assertEquals(1.5, service.weightedScore(7L), 0.0001);
    }

    // ---------------------------------------------------------------- notes

    @Test
    void rateCreatesARatingAndLogsAnInteraction() {
        when(ratings.findByUserIdAndBookId(7L, 12L)).thenReturn(Optional.empty());
        when(ratings.save(any(Rating.class))).thenAnswer(inv -> inv.getArgument(0));

        RatingResponse response = service.rate(7L, 12L, 5);

        assertEquals(5, response.stars());
        assertEquals(7L, response.userId());
        ArgumentCaptor<Interaction> logged = ArgumentCaptor.forClass(Interaction.class);
        verify(interactions).save(logged.capture());
        assertEquals(InteractionType.RATING, logged.getValue().getType());
        assertEquals(5, logged.getValue().getRating());
    }

    @Test
    void rateOnAnExistingRatingUpdatesInsteadOfCreating() {
        Rating existing = new Rating(7L, 12L, 2);
        when(ratings.findByUserIdAndBookId(7L, 12L)).thenReturn(Optional.of(existing));
        when(ratings.save(any(Rating.class))).thenAnswer(inv -> inv.getArgument(0));

        RatingResponse response = service.rate(7L, 12L, 4);

        assertEquals(4, response.stars());
        assertSame(existing, ratingSaved());
    }

    private Rating ratingSaved() {
        ArgumentCaptor<Rating> captor = ArgumentCaptor.forClass(Rating.class);
        verify(ratings).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void removeRatingDeletesTheRatingAndItsSignal() {
        Rating existing = new Rating(7L, 12L, 5);
        when(ratings.findByUserIdAndBookId(7L, 12L)).thenReturn(Optional.of(existing));

        service.removeRating(7L, 12L);

        verify(ratings).delete(existing);
        verify(interactions).deleteByUserIdAndBookIdAndType(7L, 12L, InteractionType.RATING);
    }

    @Test
    void removeRatingFailsWhenThereIsNone() {
        when(ratings.findByUserIdAndBookId(7L, 12L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.removeRating(7L, 12L));
        verify(interactions, never()).deleteByUserIdAndBookIdAndType(any(), any(), any());
    }

    // ---------------------------------------------------------------- favoris

    @Test
    void addFavoriteIsIdempotent() {
        Favorite existing = new Favorite(7L, 12L);
        when(favorites.findByUserIdAndBookId(7L, 12L)).thenReturn(Optional.of(existing));

        assertSame(existing, service.addFavorite(7L, 12L));
        verify(favorites, never()).save(any());
        verify(interactions, never()).save(any());
    }

    @Test
    void removeFavoriteFailsWhenBookIsNotAFavorite() {
        when(favorites.findByUserIdAndBookId(7L, 12L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.removeFavorite(7L, 12L));
    }

    // ---------------------------------------------------------------- retours sur recommandations

    @Test
    void acceptedFeedbackIsStoredAndLogged() {
        when(feedbacks.findByUserIdAndRecommendationId(7L, 90L)).thenReturn(Optional.empty());
        when(feedbacks.existsByUserIdAndBookIdAndVerdict(7L, 12L, FeedbackVerdict.REJECTED)).thenReturn(false);
        when(feedbacks.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.feedback(7L, 12L, 90L, FeedbackVerdict.ACCEPTED);

        ArgumentCaptor<Interaction> logged = ArgumentCaptor.forClass(Interaction.class);
        verify(interactions).save(logged.capture());
        assertEquals(InteractionType.RECO_ACCEPTED, logged.getValue().getType());
        assertEquals(90L, logged.getValue().getRecommendationId());
    }

    @Test
    void secondFeedbackOnTheSameRecommendationIsRejected() {
        when(feedbacks.findByUserIdAndRecommendationId(7L, 90L))
                .thenReturn(Optional.of(mock(com.recoia.interactionservice.entity.RecommendationFeedback.class)));
        assertThrows(IllegalArgumentException.class,
                () -> service.feedback(7L, 12L, 90L, FeedbackVerdict.ACCEPTED));
        verify(feedbacks, never()).save(any());
    }

    @Test
    void anAlreadyRejectedBookStaysExcluded() {
        when(feedbacks.findByUserIdAndRecommendationId(7L, 91L)).thenReturn(Optional.empty());
        when(feedbacks.existsByUserIdAndBookIdAndVerdict(7L, 12L, FeedbackVerdict.REJECTED)).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> service.feedback(7L, 12L, 91L, FeedbackVerdict.ACCEPTED));
        verify(feedbacks, never()).save(any());
    }

    // ---------------------------------------------------------------- commentaires

    @Test
    void addCommentTrimsContentAndLogsAnInteraction() {
        when(comments.save(any(BookComment.class))).thenAnswer(inv -> inv.getArgument(0));
        BookComment saved = service.addComment(7L, 12L, "  Très bon livre  ");
        assertEquals("Très bon livre", saved.getContent());
        verify(interactions).save(any(Interaction.class));
    }

    @Test
    void onlyTheAuthorCanEditOrDeleteAComment() {
        when(comments.findByIdAndUserId(5L, 8L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.updateComment(8L, 5L, "x"));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteComment(8L, 5L));
        verify(comments, never()).delete(any());
    }

    @Test
    void ownerCanUpdateHisComment() {
        BookComment comment = new BookComment(7L, 12L, "avant");
        when(comments.findByIdAndUserId(5L, 7L)).thenReturn(Optional.of(comment));
        BookComment updated = service.updateComment(7L, 5L, " après ");
        assertEquals("après", updated.getContent());
        assertNotNull(updated.getUpdatedAt());
    }

    // ---------------------------------------------------------------- moyennes

    private static RatingAggregate aggregate(long bookId, double average, long total) {
        RatingAggregate a = mock(RatingAggregate.class);
        when(a.getBookId()).thenReturn(bookId);
        when(a.getAverage()).thenReturn(average);
        when(a.getTotal()).thenReturn(total);
        return a;
    }

    @Test
    void ratingSummaryRoundsToTwoDecimals() {
        RatingAggregate aggregate = aggregate(12L, 4.3333333, 3);
        when(ratings.aggregateByBookIds(any())).thenReturn(List.of(aggregate));
        BookRatingSummary summary = service.ratingSummary(12L);
        assertEquals(4.33, summary.averageRating(), 0.0001);
        assertEquals(3L, summary.ratingCount());
    }

    @Test
    void ratingSummariesKeepRequestedOrderAndDefaultToZero() {
        RatingAggregate aggregate = aggregate(2L, 5.0, 1);
        when(ratings.aggregateByBookIds(any())).thenReturn(List.of(aggregate));
        List<BookRatingSummary> result = service.ratingSummaries(List.of(3L, 2L, 3L));
        assertEquals(2, result.size()); // doublon ignoré
        assertEquals(3L, result.get(0).bookId());
        assertEquals(0L, result.get(0).ratingCount());
        assertEquals(5.0, result.get(1).averageRating(), 0.0001);
    }

    @Test
    void ratingSummariesRejectEmptyOversizedOrInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.ratingSummaries(List.of()));
        List<Long> tooMany = LongStream.rangeClosed(1, 201).boxed().toList();
        assertThrows(IllegalArgumentException.class, () -> service.ratingSummaries(tooMany));
        assertThrows(IllegalArgumentException.class, () -> service.ratingSummaries(List.of(0L)));
        verify(ratings, never()).aggregateByBookIds(any());
    }

    // ---------------------------------------------------------------- résumé

    @Test
    void summaryUsesCountQueries() {
        history(interaction(12L, InteractionType.VIEW, null, null));
        when(views.countByUserId(7L)).thenReturn(4L);
        when(ratings.countByUserId(7L)).thenReturn(2L);
        when(favorites.countByUserId(7L)).thenReturn(1L);
        when(comments.countByUserId(7L)).thenReturn(3L);
        when(feedbacks.countByUserIdAndVerdict(7L, FeedbackVerdict.ACCEPTED)).thenReturn(5L);
        when(feedbacks.countByUserIdAndVerdict(7L, FeedbackVerdict.REJECTED)).thenReturn(6L);

        InteractionSummary summary = service.summary(7L);

        assertEquals(4L, summary.views());
        assertEquals(2L, summary.ratings());
        assertEquals(1L, summary.favorites());
        assertEquals(3L, summary.comments());
        assertEquals(5L, summary.acceptedRecommendations());
        assertEquals(6L, summary.rejectedRecommendations());
        assertEquals(1.0, summary.weightedScore(), 0.0001);
        verify(views, never()).findByUserIdOrderByViewedAtDesc(any());
    }
}
