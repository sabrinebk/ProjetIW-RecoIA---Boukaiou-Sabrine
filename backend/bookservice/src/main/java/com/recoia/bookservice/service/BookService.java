
package com.recoia.bookservice.service;

import com.recoia.bookservice.dto.AuthorDTO;
import com.recoia.bookservice.dto.BookRequest;
import com.recoia.bookservice.dto.BookResponse;
import com.recoia.bookservice.dto.CategoryDTO;
import com.recoia.bookservice.dto.BookSearchRequest;

import com.recoia.bookservice.entity.Author;
import com.recoia.bookservice.entity.Book;
import com.recoia.bookservice.entity.Category;

import com.recoia.bookservice.exception.ResourceNotFoundException;
import com.recoia.bookservice.exception.ConflictException;

import com.recoia.bookservice.repository.AuthorRepository;
import com.recoia.bookservice.repository.BookRepository;
import com.recoia.bookservice.repository.CategoryRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class BookService {

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;

    public BookService(
            BookRepository bookRepository,
            AuthorRepository authorRepository,
            CategoryRepository categoryRepository) {

        this.bookRepository = bookRepository;
        this.authorRepository = authorRepository;
        this.categoryRepository = categoryRepository;
    }

    // --------------------------------------------------
    // 1. Ajouter un livre
    // --------------------------------------------------

    public BookResponse createBook(BookRequest request) {

        if (request.getTitle() == null || request.getTitle().isBlank()) throw new IllegalArgumentException("Le titre est obligatoire.");
        String isbn = normalizeIsbn(request.getIsbn());

        if (isbn != null && bookRepository.existsByIsbn(isbn)) {
            throw new ConflictException("Un livre avec cet ISBN existe déjà.");
        }

        Book book = new Book();

        updateBookFields(book, request);
        updateAuthors(book, request.getAuthors());
        updateCategories(book, request.getCategories());

        Book savedBook = bookRepository.save(book);

        return mapToBookResponse(savedBook);
    }

    // --------------------------------------------------
    // 2. Modifier un livre
    // --------------------------------------------------

    public BookResponse updateBook(Long bookId, BookRequest request) {

        Book book = findBookOrThrow(bookId);

        String isbn = normalizeIsbn(request.getIsbn());

        if (isbn != null) {
            bookRepository.findByIsbn(isbn).ifPresent(existing -> {
                if (!existing.getBookId().equals(bookId)) {
                    throw new ConflictException("Cet ISBN est déjà utilisé par un autre livre.");
                }
            });
        }

        updateBookFields(book, request);
        updateAuthors(book, request.getAuthors());
        updateCategories(book, request.getCategories());

        return mapToBookResponse(bookRepository.save(book));
    }

    // --------------------------------------------------
    // 3. Consulter un livre par son identifiant
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public BookResponse getBookById(Long bookId) {

        Book book = findBookOrThrow(bookId);

        return mapToBookResponse(book);
    }

    // --------------------------------------------------
    // 4. Consulter tous les livres avec pagination
    // --------------------------------------------------

    
    @Transactional(readOnly = true)
    public Page<BookResponse> getAllBooks(
            int page,
            int size,
            String sortBy,
            String direction) {

        Pageable pageable = createPageable(
                page,
                size,
                sortBy,
                direction
        );

        return bookRepository.findAll(pageable)
                .map(this::mapToBookResponse);
    }

    // --------------------------------------------------
    // 5. Rechercher et filtrer les livres
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public Page<BookResponse> searchBooks(
            BookSearchRequest request,
            int page,
            int size,
            String sortBy,
            String direction) {

        Pageable pageable = createPageable(
                page,
                size,
                sortBy,
                direction
        );

        String keyword = normalizeText(request.getKeyword());
        String author = normalizeText(request.getAuthor());
        String category = normalizeText(request.getCategory());
        String language = normalizeText(request.getLanguage());

        Integer year = request.getPublicationYear();

        return bookRepository.searchWithFilters(
                keyword,
                author,
                category,
                language,
                year,
                pageable
        ).map(this::mapToBookResponse);
    }

    // --------------------------------------------------
    // 6. Supprimer un livre
    // --------------------------------------------------

    public void deleteBook(Long bookId) {

        Book book = findBookOrThrow(bookId);

        bookRepository.delete(book);
    }

    /** Enrichit uniquement les champs absents d'un livre depuis une source externe. */
    public BookResponse enrichBook(Long bookId, com.recoia.bookservice.dto.BookMetadataDTO metadata) {
        Book book = findBookOrThrow(bookId);
        if (isBlank(book.getDescription())) book.setDescription(metadata.getDescription());
        if (book.getPublicationYear() == null) book.setPublicationYear(metadata.getPublicationYear());
        if (book.getPageCount() == null) book.setPageCount(metadata.getPageCount());
        if (isBlank(book.getLanguage())) book.setLanguage(metadata.getLanguage());
        if (isBlank(book.getCoverUrl())) book.setCoverUrl(metadata.getCoverUrl());
        if (isBlank(book.getPreviewUrl())) book.setPreviewUrl(metadata.getPreviewUrl());
        if (book.getAuthors().isEmpty()) updateAuthors(book, metadata.getAuthors());
        if (book.getCategories().isEmpty()) updateCategories(book, metadata.getCategories());
        return mapToBookResponse(bookRepository.save(book));
    }

    private boolean isBlank(String value) { return value == null || value.isBlank(); }

    // --------------------------------------------------
    // 7. Gestion des auteurs
    // --------------------------------------------------

    private void updateAuthors(Book book, List<String> authorNames) {

        book.getAuthors().clear();

        if (authorNames == null) {
            return;
        }

        Map<String, String> uniqueNames = new LinkedHashMap<>();

        for (String name : authorNames) {

            if (name == null || name.isBlank()) {
                continue;
            }

            String cleanName = name.trim();

            uniqueNames.putIfAbsent(
                    cleanName.toLowerCase(),
                    cleanName
            );
        }

        for (String cleanName : uniqueNames.values()) {

            Author author = authorRepository
                    .findByNameIgnoreCase(cleanName)
                    .orElseGet(() -> authorRepository.save(
                            new Author(cleanName, null)
                    ));

            book.getAuthors().add(author);
        }
    }

    // --------------------------------------------------
    // 8. Gestion des catégories
    // --------------------------------------------------

    private void updateCategories(Book book, List<String> categoryNames) {

        book.getCategories().clear();

        if (categoryNames == null) {
            return;
        }

        Map<String, String> uniqueNames = new LinkedHashMap<>();

        for (String name : categoryNames) {

            if (name == null || name.isBlank()) {
                continue;
            }

            String cleanName = name.trim();

            uniqueNames.putIfAbsent(
                    cleanName.toLowerCase(),
                    cleanName
            );
        }

        for (String cleanName : uniqueNames.values()) {

            Category category = categoryRepository
                    .findByNameIgnoreCase(cleanName)
                    .orElseGet(() -> categoryRepository.save(
                            new Category(cleanName)
                    ));

            book.getCategories().add(category);
        }
    }

    // --------------------------------------------------
    // 9. Mettre à jour les informations du livre
    // --------------------------------------------------

    private void updateBookFields(Book book, BookRequest request) {

        book.setTitle(request.getTitle().trim());
        book.setIsbn(normalizeIsbn(request.getIsbn()));
        book.setDescription(request.getDescription());
        book.setPublicationYear(request.getPublicationYear());
        book.setPageCount(request.getPageCount());
        book.setLanguage(normalizeText(request.getLanguage()));
        book.setCoverUrl(normalizeText(request.getCoverUrl()));
        book.setPreviewUrl(normalizeText(request.getPreviewUrl()));
    }

    // --------------------------------------------------
    // 10. Convertir une entité Book en BookResponse
    // --------------------------------------------------

    private BookResponse mapToBookResponse(Book book) {

        BookResponse response = new BookResponse();

        response.setBookId(book.getBookId());
        response.setTitle(book.getTitle());
        response.setIsbn(book.getIsbn());
        response.setDescription(book.getDescription());
        response.setPublicationYear(book.getPublicationYear());
        response.setPageCount(book.getPageCount());
        response.setLanguage(book.getLanguage());
        response.setCoverUrl(book.getCoverUrl());
        response.setPreviewUrl(book.getPreviewUrl());
        response.setCreatedAt(book.getCreatedAt());

        List<AuthorDTO> authors = book.getAuthors()
                .stream()
                .map(author -> new AuthorDTO(
                        author.getAuthorId(),
                        author.getName(),
                        author.getBiography()
                ))
                .toList();

        List<CategoryDTO> categories = book.getCategories()
                .stream()
                .map(category -> new CategoryDTO(
                        category.getCategoryId(),
                        category.getName()
                ))
                .toList();

        response.setAuthors(authors);
        response.setCategories(categories);

        return response;
    }

    // --------------------------------------------------
    // 11. Vérifier l'existence d'un livre
    // --------------------------------------------------

    private Book findBookOrThrow(Long bookId) {

        return bookRepository.findById(bookId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Livre introuvable avec l'identifiant : " + bookId
                ));
    }

    // --------------------------------------------------
    // 12. Créer les paramètres de pagination et de tri
    // --------------------------------------------------

    
private Pageable createPageable(
        int page,
        int size,
        String sortBy,
        String direction) {

    // Vérifier le numéro de page
    if (page < 0) {
        throw new IllegalArgumentException(
                "Le numéro de page doit être positif ou nul."
        );
    }

    // Vérifier la taille de page
    if (size < 1 || size > 100) {
        throw new IllegalArgumentException(
                "La taille de page doit être comprise entre 1 et 100."
        );
    }

    // Valeurs par défaut
    if (sortBy == null || sortBy.isBlank()) {
        sortBy = "createdAt";
    } else {
        sortBy = sortBy.trim();
    }

    if (direction == null || direction.isBlank()) {
        direction = "DESC";
    } else {
        direction = direction.trim();
    }

    // Autoriser uniquement les champs définis
    List<String> allowedFields = List.of(
            "title",
            "publicationYear",
            "createdAt",
            "pageCount"
    );

    if (!allowedFields.contains(sortBy)) {
        throw new IllegalArgumentException(
                "Champ de tri non autorisé : " + sortBy
        );
    }

    // Vérifier la direction du tri
    Sort.Direction sortDirection;

    try {
        sortDirection = Sort.Direction.fromString(direction);
    } catch (IllegalArgumentException exception) {
        throw new IllegalArgumentException(
                "La direction doit être ASC ou DESC."
        );
    }

    Sort sort = Sort.by(sortDirection, sortBy);

    return PageRequest.of(page, size, sort);
}
    // --------------------------------------------------
    // 13. Normaliser les chaînes de caractères
    // --------------------------------------------------

    private String normalizeText(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private String normalizeIsbn(String isbn) {

        if (isbn == null || isbn.isBlank()) {
            return null;
        }

        return isbn.trim().replaceAll("[\\s-]", "");
    }
}