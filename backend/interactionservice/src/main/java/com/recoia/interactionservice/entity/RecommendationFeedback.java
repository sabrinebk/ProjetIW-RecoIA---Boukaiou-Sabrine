package com.recoia.interactionservice.entity;
import jakarta.persistence.*; import java.time.LocalDateTime; import com.recoia.interactionservice.enums.FeedbackVerdict;
@Entity @Table(name="reco_feedback",uniqueConstraints=@UniqueConstraint(name="uk_feedback_user_recommendation",columnNames={"user_id","recommendation_id"}))
public class RecommendationFeedback {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="reco_feedback_id") private Long id;
 @Column(name="user_id",nullable=false) private Long userId; @Column(name="book_id",nullable=false) private Long bookId;
 @Column(name="recommendation_id",nullable=false) private Long recommendationId;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private FeedbackVerdict verdict;
 @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
 protected RecommendationFeedback(){} public RecommendationFeedback(Long u,Long b,Long r,FeedbackVerdict v){userId=u;bookId=b;recommendationId=r;verdict=v;createdAt=LocalDateTime.now();}
 public Long getId(){return id;} public Long getUserId(){return userId;} public Long getBookId(){return bookId;} public Long getRecommendationId(){return recommendationId;} public FeedbackVerdict getVerdict(){return verdict;} public LocalDateTime getCreatedAt(){return createdAt;}
}
