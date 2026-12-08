package com.recoia.interactionservice.entity;
import jakarta.persistence.*; import java.time.LocalDateTime;
@Entity @Table(name="ratings", uniqueConstraints=@UniqueConstraint(name="uk_rating_user_book",columnNames={"user_id","book_id"}))
public class Rating {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="rating_id") private Long id;
 @Column(name="user_id",nullable=false) private Long userId; @Column(name="book_id",nullable=false) private Long bookId;
 @Column(nullable=false) private Integer stars; @Column(name="rated_at",nullable=false) private LocalDateTime ratedAt;
 protected Rating(){} public Rating(Long u,Long b,Integer s){userId=u;bookId=b;stars=s;ratedAt=LocalDateTime.now();}
 public void update(Integer s){stars=s;ratedAt=LocalDateTime.now();} public Long getId(){return id;} public Long getUserId(){return userId;} public Long getBookId(){return bookId;} public Integer getStars(){return stars;} public LocalDateTime getRatedAt(){return ratedAt;}
}
