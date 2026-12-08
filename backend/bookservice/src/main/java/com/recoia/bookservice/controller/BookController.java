
package com.recoia.bookservice.controller;

import com.recoia.bookservice.dto.BookRequest;
import com.recoia.bookservice.dto.BookResponse;
import com.recoia.bookservice.dto.BookSearchRequest;
import com.recoia.bookservice.service.BookService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    // -----------------------------------------
    // 1. Ajouter un livre
    // POST /api/books
    // -----------------------------------------

    @PostMapping
    public ResponseEntity<BookResponse> createBook(
            @Valid @RequestBody BookRequest request) {

        BookResponse response = bookService.createBook(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // -----------------------------------------
    // 2. Consulter tous les livres
    // GET /api/books
    // -----------------------------------------

    @GetMapping
    public ResponseEntity<Page<BookResponse>> getAllBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String direction) {

        Page<BookResponse> books =
                bookService.getAllBooks(page, size, sortBy, direction);

        return ResponseEntity.ok(books);
    }

    // -----------------------------------------
    // 3. Consulter un livre par son ID
    // GET /api/books/{id}
    // -----------------------------------------

    @GetMapping("/{bookId}")
    public ResponseEntity<BookResponse> getBookById(
            @PathVariable Long bookId) {

        return ResponseEntity.ok(
                bookService.getBookById(bookId)
        );
    }

    // -----------------------------------------
    // 4. Modifier un livre
    // PUT /api/books/{id}
    // -----------------------------------------

    @PutMapping("/{bookId}")
    public ResponseEntity<BookResponse> updateBook(
            @PathVariable Long bookId,
            @Valid @RequestBody BookRequest request) {

        return ResponseEntity.ok(
                bookService.updateBook(bookId, request)
        );
    }

    // -----------------------------------------
    // 5. Supprimer un livre
    // DELETE /api/books/{id}
    // -----------------------------------------

    @DeleteMapping("/{bookId}")
    public ResponseEntity<Void> deleteBook(
            @PathVariable Long bookId) {

        bookService.deleteBook(bookId);

        return ResponseEntity.noContent().build();
    }

    // -----------------------------------------
    // 6. Recherche multicritères
    // GET /api/books/search
    // -----------------------------------------

    @GetMapping("/search")
    public ResponseEntity<Page<BookResponse>> searchBooks(

            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) Integer year,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,

            @RequestParam(defaultValue = "title") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {

        BookSearchRequest request = new BookSearchRequest();

        request.setKeyword(keyword);
        request.setAuthor(author);
        request.setCategory(category);
        request.setLanguage(language);
        request.setPublicationYear(year);

        Page<BookResponse> books = bookService.searchBooks(
                request,
                page,
                size,
                sortBy,
                direction
        );

        return ResponseEntity.ok(books);
    }
}