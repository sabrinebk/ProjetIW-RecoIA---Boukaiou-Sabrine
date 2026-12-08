package com.recoia.bookservice.service;

import com.recoia.bookservice.dto.CategoryDTO;
import com.recoia.bookservice.entity.Category;
import com.recoia.bookservice.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<CategoryDTO> getAllCategories() {
        return categoryRepository.findAll()
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    public List<CategoryDTO> searchCategories(String name) {
        if (name == null || name.isBlank()) {
            return getAllCategories();
        }

        return categoryRepository.findByNameContainingIgnoreCase(name.trim())
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    public CategoryDTO getById(Long id) {
        Category c=categoryRepository.findById(id).orElseThrow(() -> new com.recoia.bookservice.exception.ResourceNotFoundException("Catégorie introuvable : "+id));
        return mapToDTO(c);
    }

    @Transactional
    public CategoryDTO create(CategoryDTO dto) {
        if(dto.getName()==null || dto.getName().isBlank()) throw new IllegalArgumentException("Le nom de la catégorie est obligatoire.");
        String name=dto.getName().trim();
        if(categoryRepository.existsByNameIgnoreCase(name)) throw new com.recoia.bookservice.exception.ConflictException("Cette catégorie existe déjà.");
        return mapToDTO(categoryRepository.save(new Category(name)));
    }

    @Transactional
    public CategoryDTO update(Long id, CategoryDTO dto) {
        Category c=categoryRepository.findById(id).orElseThrow(() -> new com.recoia.bookservice.exception.ResourceNotFoundException("Catégorie introuvable : "+id));
        if(dto.getName()==null || dto.getName().isBlank()) throw new IllegalArgumentException("Le nom de la catégorie est obligatoire.");
        String name=dto.getName().trim();
        categoryRepository.findByNameIgnoreCase(name).ifPresent(existing -> { if(!existing.getCategoryId().equals(id)) throw new com.recoia.bookservice.exception.ConflictException("Cette catégorie existe déjà."); });
        c.setName(name); return mapToDTO(categoryRepository.save(c));
    }

    @Transactional
    public void delete(Long id) {
        Category c=categoryRepository.findById(id).orElseThrow(() -> new com.recoia.bookservice.exception.ResourceNotFoundException("Catégorie introuvable : "+id));
        if(!c.getBooks().isEmpty()) throw new IllegalArgumentException("Impossible de supprimer cette catégorie : elle est associée à un ou plusieurs livres.");
        categoryRepository.delete(c);
    }

    private CategoryDTO mapToDTO(Category category) {
        CategoryDTO dto = new CategoryDTO();
        dto.setCategoryId(category.getCategoryId());
        dto.setName(category.getName());
        return dto;
    }
}