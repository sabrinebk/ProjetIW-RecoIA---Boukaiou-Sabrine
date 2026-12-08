package com.recoia.interactionservice.entity;
import jakarta.persistence.*; import java.time.LocalDateTime; import com.recoia.interactionservice.enums.InteractionType;
@Entity @Table(name="interaction",indexes={@Index(name="idx_interaction_user_book",columnList="user_id,book_id"),@Index(name="idx_interaction_user_type",columnList="user_id,interaction_type")})
public class Interaction {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="interaction_id") private Long id;
 @Column(name="user_id",nullable=false) private Long userId; @Column(name="book_id") private Long bookId;
 @Column(name="category_id") private Long categoryId; @Column(name="category_name",length=150) private String categoryName;
 @Enumerated(EnumType.STRING) @Column(name="interaction_type",nullable=false,length=32) private InteractionType type;
 private Integer rating; @Column(name="recommendation_id") private Long recommendationId;
 @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
 protected Interaction(){}
 public Interaction(Long u,Long b,Long c,String cn,InteractionType t,Integer r,Long reco){userId=u;bookId=b;categoryId=c;categoryName=cn;type=t;rating=r;recommendationId=reco;createdAt=LocalDateTime.now();}
 public Long getId(){return id;} public Long getUserId(){return userId;} public Long getBookId(){return bookId;} public Long getCategoryId(){return categoryId;} public String getCategoryName(){return categoryName;} public InteractionType getType(){return type;} public Integer getRating(){return rating;} public Long getRecommendationId(){return recommendationId;} public LocalDateTime getCreatedAt(){return createdAt;}
}
