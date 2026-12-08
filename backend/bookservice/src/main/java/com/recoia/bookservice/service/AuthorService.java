package com.recoia.bookservice.service;

import com.recoia.bookservice.dto.AuthorDTO;
import com.recoia.bookservice.entity.Author;
import com.recoia.bookservice.repository.AuthorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class AuthorService {

    private final AuthorRepository authorRepository;

    public AuthorService(AuthorRepository authorRepository) {
        this.authorRepository = authorRepository;
    }

    public List<AuthorDTO> getAllAuthors() {
        return authorRepository.findAll()
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    public List<AuthorDTO> searchAuthors(String name) {
        if (name == null || name.isBlank()) {
            return getAllAuthors();
        }

        return authorRepository.findByNameContainingIgnoreCase(name.trim())
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    public AuthorDTO getById(Long id) {
        Author a=authorRepository.findById(id).orElseThrow(() -> new com.recoia.bookservice.exception.ResourceNotFoundException("Auteur introuvable : "+id));
        return mapToDTO(a);
    }

    @Transactional
    public AuthorDTO create(AuthorDTO dto) {
        if (dto.getName() == null || dto.getName().isBlank()) throw new IllegalArgumentException("Le nom de l'auteur est obligatoire.");
        String name=dto.getName().trim();
        if (authorRepository.existsByNameIgnoreCase(name)) throw new com.recoia.bookservice.exception.ConflictException("Cet auteur existe déjà.");
        return mapToDTO(authorRepository.save(new Author(name, dto.getBiography())));
    }

    @Transactional
    public AuthorDTO update(Long id, AuthorDTO dto) {
        Author a=authorRepository.findById(id).orElseThrow(() -> new com.recoia.bookservice.exception.ResourceNotFoundException("Auteur introuvable : "+id));
        if (dto.getName() == null || dto.getName().isBlank()) throw new IllegalArgumentException("Le nom de l'auteur est obligatoire.");
        String name=dto.getName().trim();
        authorRepository.findByNameIgnoreCase(name).ifPresent(existing -> { if(!existing.getAuthorId().equals(id)) throw new com.recoia.bookservice.exception.ConflictException("Cet auteur existe déjà."); });
        a.setName(name); a.setBiography(dto.getBiography()); return mapToDTO(authorRepository.save(a));
    }

    @Transactional
    public void delete(Long id) {
        Author a=authorRepository.findById(id).orElseThrow(() -> new com.recoia.bookservice.exception.ResourceNotFoundException("Auteur introuvable : "+id));
        if (!a.getBooks().isEmpty()) throw new IllegalArgumentException("Impossible de supprimer cet auteur : il est associé à un ou plusieurs livres.");
        authorRepository.delete(a);
    }

    private AuthorDTO mapToDTO(Author author) {
        AuthorDTO dto = new AuthorDTO();
        dto.setAuthorId(author.getAuthorId());
        dto.setName(author.getName());
        dto.setBiography(author.getBiography());
        return dto;
    }
}