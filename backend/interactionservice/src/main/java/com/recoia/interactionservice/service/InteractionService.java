package com.recoia.interactionservice.service;

import com.recoia.interactionservice.dto.*;
import com.recoia.interactionservice.entity.*;
import com.recoia.interactionservice.enums.FeedbackVerdict;
import com.recoia.interactionservice.enums.InteractionType;
import com.recoia.interactionservice.exception.ResourceNotFoundException;
import com.recoia.interactionservice.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class InteractionService {
    private static final int MAX_SUMMARY_IDS = 200;

    private final ViewRepository views;
    private final RatingRepository ratings;
    private final FavoriteRepository favorites;
    private final RecommendationFeedbackRepository feedbacks;
    private final InteractionRepository interactions;
    private final BookCommentRepository comments;

    public InteractionService(ViewRepository views,
                              RatingRepository ratings,
                              FavoriteRepository favorites,
                              RecommendationFeedbackRepository feedbacks,
                              InteractionRepository interactions,
                              BookCommentRepository comments) {
        this.views = views;
        this.ratings = ratings;
        this.favorites = favorites;
        this.feedbacks = feedbacks;
        this.interactions = interactions;
        this.comments = comments;
    }

    @Transactional
    public View recordView(Long userId, Long bookId) {
        View saved = views.save(new View(userId, bookId));
        interactions.save(new Interaction(userId, bookId, null, null, InteractionType.VIEW, null, null));
        return saved;
    }

    @Transactional
    public RatingResponse rate(Long userId, Long bookId, Integer stars) {
        Rating rating = ratings.findByUserIdAndBookId(userId, bookId)
                .map(existing -> { existing.update(stars); return existing; })
                .orElseGet(() -> new Rating(userId, bookId, stars));
        Rating saved = ratings.save(rating);
        interactions.save(new Interaction(userId, bookId, null, null, InteractionType.RATING, stars, null));
        return new RatingResponse(saved.getId(), saved.getUserId(), saved.getBookId(),
                saved.getStars(), saved.getRatedAt());
    }

    @Transactional
    public void removeRating(Long userId, Long bookId) {
        Rating rating = ratings.findByUserIdAndBookId(userId, bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Rating not found for this book."));
        ratings.delete(rating);
        // A deleted current rating must no longer influence the recommendation score.
        interactions.deleteByUserIdAndBookIdAndType(userId, bookId, InteractionType.RATING);
    }

    @Transactional
    public Favorite addFavorite(Long userId, Long bookId) {
        return favorites.findByUserIdAndBookId(userId, bookId).orElseGet(() -> {
            Favorite saved = favorites.save(new Favorite(userId, bookId));
            interactions.save(new Interaction(userId, bookId, null, null,
                    InteractionType.FAVORITE_ADDED, null, null));
            return saved;
        });
    }

    @Transactional
    public void removeFavorite(Long userId, Long bookId) {
        Favorite favorite = favorites.findByUserIdAndBookId(userId, bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Favorite not found for this book."));
        favorites.delete(favorite);
        interactions.save(new Interaction(userId, bookId, null, null,
                InteractionType.FAVORITE_REMOVED, null, null));
    }

    @Transactional
    public RecommendationFeedback feedback(Long userId, Long bookId, Long recommendationId,
                                           FeedbackVerdict verdict) {
        if (feedbacks.findByUserIdAndRecommendationId(userId, recommendationId).isPresent()) {
            throw new IllegalArgumentException("Feedback has already been submitted for this recommendation.");
        }
        if (feedbacks.existsByUserIdAndBookIdAndVerdict(userId, bookId, FeedbackVerdict.REJECTED)) {
            throw new IllegalArgumentException("This book was already rejected and must remain excluded.");
        }

        RecommendationFeedback saved = feedbacks.save(
                new RecommendationFeedback(userId, bookId, recommendationId, verdict));
        InteractionType type = verdict == FeedbackVerdict.ACCEPTED
                ? InteractionType.RECO_ACCEPTED : InteractionType.RECO_REJECTED;
        interactions.save(new Interaction(userId, bookId, null, null, type, null, recommendationId));
        return saved;
    }

    @Transactional
    public BookComment addComment(Long userId, Long bookId, String content) {
        BookComment saved = comments.save(new BookComment(userId, bookId, content.trim()));
        interactions.save(new Interaction(userId, bookId, null, null,
                InteractionType.COMMENT, null, null));
        return saved;
    }

    @Transactional
    public BookComment updateComment(Long userId, Long commentId, String content) {
        BookComment comment = comments.findByIdAndUserId(commentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found or not owned by current user."));
        comment.update(content.trim());
        return comment;
    }

    @Transactional
    public void deleteComment(Long userId, Long commentId) {
        BookComment comment = comments.findByIdAndUserId(commentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found or not owned by current user."));
        comments.delete(comment);
    }

    @Transactional
    public Interaction recordCategorySearch(Long userId, Long categoryId, String categoryName) {
        return interactions.save(new Interaction(userId, null, categoryId,
                categoryName.trim(), InteractionType.CATEGORY_SEARCH, null, null));
    }

    @Transactional(readOnly = true)
    public BookRatingSummary ratingSummary(Long bookId) {
        return ratingSummaries(List.of(bookId)).get(0);
    }

    /**
     * Moyennes de plusieurs livres en une seule requête SQL (évite le N+1 côté catalogue / Angular).
     * Un livre sans note renvoie 0 / 0. L'ordre demandé est conservé, les doublons sont ignorés.
     */
    @Transactional(readOnly = true)
    public List<BookRatingSummary> ratingSummaries(Collection<Long> bookIds) {
        if (bookIds == null || bookIds.isEmpty()) {
            throw new IllegalArgumentException("At least one book id is required.");
        }
        Set<Long> ids = new LinkedHashSet<>(bookIds);
        if (ids.size() > MAX_SUMMARY_IDS) {
            throw new IllegalArgumentException("At most " + MAX_SUMMARY_IDS + " book ids are allowed per request.");
        }
        if (ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("Book ids must be positive.");
        }
        Map<Long, RatingAggregate> byBook = ratings.aggregateByBookIds(ids).stream()
                .collect(Collectors.toMap(RatingAggregate::getBookId, a -> a));
        return ids.stream().map(id -> {
            RatingAggregate aggregate = byBook.get(id);
            if (aggregate == null) {
                return new BookRatingSummary(id, 0.0, 0L);
            }
            double average = aggregate.getAverage() == null ? 0.0 : aggregate.getAverage();
            return new BookRatingSummary(id, Math.round(average * 100.0) / 100.0,
                    aggregate.getTotal() == null ? 0L : aggregate.getTotal());
        }).toList();
    }

    @Transactional(readOnly = true)
    public InteractionSummary summary(Long userId) {
        List<Interaction> history = interactions.findByUserIdOrderByCreatedAtDesc(userId);
        return new InteractionSummary(userId,
                views.countByUserId(userId),
                ratings.countByUserId(userId),
                favorites.countByUserId(userId),
                feedbacks.countByUserIdAndVerdict(userId, FeedbackVerdict.ACCEPTED),
                feedbacks.countByUserIdAndVerdict(userId, FeedbackVerdict.REJECTED),
                comments.countByUserId(userId),
                weightedScoreFromHistory(userId, history));
    }

    @Transactional(readOnly = true)
    public double weightedScore(Long userId) {
        return weightedScoreFromHistory(userId,
                interactions.findByUserIdOrderByCreatedAtDesc(userId));
    }

    private double weightedScoreFromHistory(Long userId, List<Interaction> history) {
        double bookScore = calculateBookSignals(userId, history).stream()
                .mapToDouble(WeightSignal::score).sum();
        long categorySearches = history.stream()
                .filter(i -> i.getType() == InteractionType.CATEGORY_SEARCH).count();
        return bookScore + categorySearches * 0.5;
    }

    @Transactional(readOnly = true)
    public List<WeightSignal> signals(Long userId) {
        return calculateBookSignals(userId, interactions.findByUserIdOrderByCreatedAtDesc(userId));
    }

    private List<WeightSignal> calculateBookSignals(Long userId, List<Interaction> history) {
        Map<Long, List<Interaction>> byBook = history.stream()
                .filter(i -> i.getBookId() != null)
                .collect(Collectors.groupingBy(Interaction::getBookId));
        Set<Long> favoriteBookIds = favorites.findByUserId(userId).stream()
                .map(Favorite::getBookId).collect(Collectors.toSet());

        return byBook.entrySet().stream().map(entry -> {
            Long bookId = entry.getKey();
            List<Interaction> bookHistory = entry.getValue();
            boolean viewed = bookHistory.stream().anyMatch(i -> i.getType() == InteractionType.VIEW);
            boolean favorite = favoriteBookIds.contains(bookId);
            boolean excluded = bookHistory.stream().anyMatch(i -> i.getType() == InteractionType.RECO_REJECTED);
            Interaction latestRating = bookHistory.stream()
                    .filter(i -> i.getType() == InteractionType.RATING)
                    .max(Comparator.comparing(Interaction::getCreatedAt)
                            .thenComparing(Interaction::getId, Comparator.nullsFirst(Comparator.naturalOrder())))
                    .orElse(null);
            long acceptedCount = bookHistory.stream().filter(i -> i.getType() == InteractionType.RECO_ACCEPTED).count();
            long rejectedCount = bookHistory.stream().filter(i -> i.getType() == InteractionType.RECO_REJECTED).count();

            double score = (viewed ? 1.0 : 0.0)
                    + (favorite ? 3.0 : 0.0)
                    + (latestRating == null ? 0.0 : ratingWeight(latestRating.getRating()))
                    + acceptedCount * 2.0
                    - rejectedCount * 2.0;
            return new WeightSignal(bookId, score, excluded, viewed, latestRating != null, favorite);
        }).sorted(Comparator.comparing(WeightSignal::excluded)
                .thenComparing(WeightSignal::score, Comparator.reverseOrder())).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryWeightSignal> categorySignals(Long userId) {
        List<Interaction> searches = interactions.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(i -> i.getType() == InteractionType.CATEGORY_SEARCH).toList();
        Map<String, List<Interaction>> grouped = searches.stream().collect(Collectors.groupingBy(
                i -> i.getCategoryId() != null ? "id:" + i.getCategoryId()
                        : "name:" + i.getCategoryName().trim().toLowerCase(Locale.ROOT)));

        return grouped.values().stream().map(group -> {
            Interaction first = group.get(0);
            long count = group.size();
            return new CategoryWeightSignal(first.getCategoryId(), first.getCategoryName(), count, count * 0.5);
        }).sorted(Comparator.comparing(CategoryWeightSignal::score).reversed()).toList();
    }

    private double ratingWeight(Integer stars) {
        if (stars == null) return 0.0;
        return switch (stars) {
            case 5 -> 5.0;
            case 4 -> 3.0;
            case 3 -> 0.0;
            case 2 -> -2.0;
            case 1 -> -3.0;
            default -> 0.0;
        };
    }

    @Transactional(readOnly = true)
    public List<View> views(Long userId) { return views.findByUserIdOrderByViewedAtDesc(userId); }
    @Transactional(readOnly = true)
    public List<Rating> ratings(Long userId) { return ratings.findByUserIdOrderByRatedAtDesc(userId); }
    @Transactional(readOnly = true)
    public List<Favorite> favorites(Long userId) { return favorites.findByUserIdOrderByCreatedAtDesc(userId); }
    @Transactional(readOnly = true)
    public List<RecommendationFeedback> feedbacks(Long userId) { return feedbacks.findByUserIdOrderByCreatedAtDesc(userId); }
    @Transactional(readOnly = true)
    public List<BookComment> commentsForBook(Long bookId) { return comments.findByBookIdOrderByCreatedAtDesc(bookId); }
    @Transactional(readOnly = true)
    public List<BookComment> myComments(Long userId) { return comments.findByUserIdOrderByCreatedAtDesc(userId); }
}
