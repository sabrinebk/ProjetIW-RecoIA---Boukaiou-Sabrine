package com.recoia.bookservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class BookRequest {

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 500, message = "Le titre ne doit pas dépasser 500 caractères")
    private String title;

    @Size(max = 30, message = "L'ISBN ne doit pas dépasser 30 caractères")
    private String isbn;

    private String description;

    @Min(value = 0, message = "L'année doit être positive")
    @Max(value = 2100, message = "L'année est invalide")
    private Integer publicationYear;

    @Min(value = 1, message = "Le nombre de pages doit être supérieur à zéro")
    private Integer pageCount;

    private String language;

    private String coverUrl;

    private String previewUrl;

    @Size(max = 20, message = "Maximum 20 auteurs par livre")
    private List<@NotBlank(message = "Le nom de l'auteur ne peut pas être vide") String> authors;

    @Size(max = 20, message = "Maximum 20 catégories par livre")
    private List<@NotBlank(message = "Le nom de la catégorie ne peut pas être vide") String> categories;

    public BookRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(Integer publicationYear) {
        this.publicationYear = publicationYear;
    }

    public Integer getPageCount() {
        return pageCount;
    }

    public void setPageCount(Integer pageCount) {
        this.pageCount = pageCount;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getPreviewUrl() {
        return previewUrl;
    }

    public void setPreviewUrl(String previewUrl) {
        this.previewUrl = previewUrl;
    }

    public List<String> getAuthors() {
        return authors;
    }

    public void setAuthors(List<String> authors) {
        this.authors = authors;
    }

    public List<String> getCategories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        this.categories = categories;
    }
}