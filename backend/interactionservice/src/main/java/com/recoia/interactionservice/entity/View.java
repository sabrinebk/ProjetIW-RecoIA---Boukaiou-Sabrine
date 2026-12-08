package com.recoia.interactionservice.entity;
import jakarta.persistence.*; import java.time.LocalDateTime;
@Entity @Table(name="views", indexes={@Index(name="idx_view_user_book",columnList="user_id,book_id"),@Index(name="idx_viewed_at",columnList="viewed_at")})
public class View {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="view_id") private Long id;
 @Column(name="user_id",nullable=false) private Long userId; @Column(name="book_id",nullable=false) private Long bookId;
 @Column(name="viewed_at",nullable=false) private LocalDateTime viewedAt;
 protected View(){} public View(Long u,Long b){userId=u;bookId=b;viewedAt=LocalDateTime.now();}
 public Long getId(){return id;} public Long getUserId(){return userId;} public Long getBookId(){return bookId;} public LocalDateTime getViewedAt(){return viewedAt;}
}
