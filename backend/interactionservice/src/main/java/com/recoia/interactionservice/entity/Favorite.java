package com.recoia.interactionservice.entity;
import jakarta.persistence.*; import java.time.LocalDateTime;
@Entity @Table(name="favorites",uniqueConstraints=@UniqueConstraint(name="uk_favorite_user_book",columnNames={"user_id","book_id"}))
public class Favorite {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="favorite_id") private Long id;
 @Column(name="user_id",nullable=false) private Long userId; @Column(name="book_id",nullable=false) private Long bookId;
 @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
 protected Favorite(){} public Favorite(Long u,Long b){userId=u;bookId=b;createdAt=LocalDateTime.now();}
 public Long getId(){return id;} public Long getUserId(){return userId;} public Long getBookId(){return bookId;} public LocalDateTime getCreatedAt(){return createdAt;}
}
