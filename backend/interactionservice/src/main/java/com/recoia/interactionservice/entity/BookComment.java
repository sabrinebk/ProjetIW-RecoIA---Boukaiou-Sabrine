package com.recoia.interactionservice.entity;
import jakarta.persistence.*; import java.time.LocalDateTime;
@Entity @Table(name="book_comments",indexes=@Index(name="idx_comment_book_created",columnList="book_id,created_at"))
public class BookComment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="comment_id") private Long id;
 @Column(name="user_id",nullable=false) private Long userId; @Column(name="book_id",nullable=false) private Long bookId;
 @Column(nullable=false,length=2000) private String content; @Column(name="created_at",nullable=false) private LocalDateTime createdAt; @Column(name="updated_at") private LocalDateTime updatedAt;
 protected BookComment(){} public BookComment(Long u,Long b,String c){userId=u;bookId=b;content=c;createdAt=LocalDateTime.now();}
 public void update(String c){content=c;updatedAt=LocalDateTime.now();} public Long getId(){return id;} public Long getUserId(){return userId;} public Long getBookId(){return bookId;} public String getContent(){return content;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;}
}
