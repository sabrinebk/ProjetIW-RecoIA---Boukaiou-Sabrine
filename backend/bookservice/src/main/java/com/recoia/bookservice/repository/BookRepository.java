
package com.recoia.bookservice.repository;

import com.recoia.bookservice.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    // Recherche d'un livre par ISBN
    Optional<Book> findByIsbn(String isbn);

    // Vérifier si un ISBN existe déjà
    boolean existsByIsbn(String isbn);

    // Recherche par titre (insensible à la casse)
    Page<Book> findByTitleContainingIgnoreCase(
            String title,
            Pageable pageable
    );

    // Recherche par langue
    Page<Book> findByLanguageIgnoreCase(
            String language,
            Pageable pageable
    );

    // Recherche par année de publication
    Page<Book> findByPublicationYear(
            Integer year,
            Pageable pageable
    );

    // Recherche par auteur
    Page<Book> findDistinctByAuthors_NameContainingIgnoreCase(
            String authorName,
            Pageable pageable
    );

    // Recherche par catégorie
    Page<Book> findDistinctByCategories_NameIgnoreCase(
            String categoryName,
            Pageable pageable
    );

    // Recherche globale : titre, description ou auteur
    @Query("""
        SELECT DISTINCT b
        FROM Book b
        LEFT JOIN b.authors a
        WHERE LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
           OR LOWER(b.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
           OR LOWER(a.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
        """)
    Page<Book> searchBooks(
            @Param("keyword") String keyword,
            Pageable pageable
    );



    // Recherche multicritères avec pagination
    @Query(
        value = """
            SELECT DISTINCT b
            FROM Book b
            LEFT JOIN b.authors a
            LEFT JOIN b.categories c
            WHERE (
                :keyword IS NULL
                OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(b.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(a.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
            )
            AND (
                :author IS NULL
                OR LOWER(a.name) LIKE LOWER(CONCAT('%', :author, '%'))
            )
            AND (
                :category IS NULL
                OR LOWER(c.name) = LOWER(:category)
            )
            AND (
                :language IS NULL
                OR LOWER(b.language) = LOWER(:language)
            )
            AND (
                :year IS NULL
                OR b.publicationYear = :year
            )
            """,
        countQuery = """
            SELECT COUNT(DISTINCT b.bookId)
            FROM Book b
            LEFT JOIN b.authors a
            LEFT JOIN b.categories c
            WHERE (
                :keyword IS NULL
                OR LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(b.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(a.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
            )
            AND (
                :author IS NULL
                OR LOWER(a.name) LIKE LOWER(CONCAT('%', :author, '%'))
            )
            AND (
                :category IS NULL
                OR LOWER(c.name) = LOWER(:category)
            )
            AND (
                :language IS NULL
                OR LOWER(b.language) = LOWER(:language)
            )
            AND (
                :year IS NULL
                OR b.publicationYear = :year
            )
            """
    )
    Page<Book> searchWithFilters(
            @Param("keyword") String keyword,
            @Param("author") String author,
            @Param("category") String category,
            @Param("language") String language,
            @Param("year") Integer year,
            Pageable pageable
    );

}