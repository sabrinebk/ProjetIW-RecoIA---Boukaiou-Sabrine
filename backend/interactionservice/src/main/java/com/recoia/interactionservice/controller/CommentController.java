package com.recoia.interactionservice.controller;

import com.recoia.interactionservice.dto.CommentRequest;
import com.recoia.interactionservice.dto.CommentUpdateRequest;
import com.recoia.interactionservice.entity.BookComment;
import com.recoia.interactionservice.service.CurrentUserService;
import com.recoia.interactionservice.service.InteractionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Validated
@RequestMapping({"/api/comments", "/api/v1/comments", "/api/interactions/comments", "/api/v1/interactions/comments"})
public class CommentController {
    private final InteractionService service;
    private final CurrentUserService currentUser;

    public CommentController(InteractionService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping
    public ResponseEntity<BookComment> add(@Valid @RequestBody CommentRequest request) {
        BookComment comment = service.addComment(currentUser.requireUserId(), request.bookId(), request.content());
        return ResponseEntity.status(HttpStatus.CREATED).body(comment);
    }

    @GetMapping("/book/{bookId}")
    public List<BookComment> byBook(@PathVariable @Positive Long bookId) {
        return service.commentsForBook(bookId);
    }

    @GetMapping("/mine")
    public List<BookComment> mine() {
        return service.myComments(currentUser.requireUserId());
    }

    @PutMapping("/{commentId}")
    public BookComment update(
            @PathVariable @Positive Long commentId,
            @Valid @RequestBody CommentUpdateRequest request) {
        return service.updateComment(currentUser.requireUserId(), commentId, request.content());
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> delete(@PathVariable @Positive Long commentId) {
        service.deleteComment(currentUser.requireUserId(), commentId);
        return ResponseEntity.noContent().build();
    }
}
