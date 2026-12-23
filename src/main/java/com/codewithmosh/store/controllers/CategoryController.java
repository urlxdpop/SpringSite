package com.codewithmosh.store.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import com.codewithmosh.store.DTOs.CategoryDto;
import com.codewithmosh.store.mappers.CategoryMapper;
import com.codewithmosh.store.repositories.CategoryRepository;
import com.codewithmosh.store.services.CategoryService;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PutMapping;



@RestController
@AllArgsConstructor
@RequestMapping("/categories")
public class CategoryController {
    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final CategoryService categoryService;

    @GetMapping
    public Iterable<CategoryDto> getAllCategories() {
        return categoryRepository.findAll()
            .stream()
            .map(categoryMapper::toDto)
            .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoryDto> getCategoryById(@PathVariable Byte id) {
        var category = categoryRepository.findById(id);

        if (category.isEmpty())
            return ResponseEntity.notFound().build();

        return ResponseEntity.ok(categoryMapper.toDto(category.get()));
    }

    @PostMapping
    public ResponseEntity<CategoryDto> postCategory(
        @Valid @RequestBody CategoryDto request, UriComponentsBuilder uriComponentsBuilder) {
        var category = categoryMapper.toEntity(request);
        
        categoryRepository.save(category);

        var categoryDto = categoryMapper.toDto(category);
        var uri = uriComponentsBuilder.path("/categories/{id}").buildAndExpand(categoryDto.id).toUri();

        return ResponseEntity.created(uri).body(categoryDto);
    }

    @PutMapping("/{id}")
    public CategoryDto updateCategory(@PathVariable Byte id, @Valid @RequestBody CategoryDto entity) {
        return categoryMapper.toDto(categoryService.update(id, entity));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Byte id) {
        categoryService.delete(id);
        return ResponseEntity.noContent().build();
    }
    
}
