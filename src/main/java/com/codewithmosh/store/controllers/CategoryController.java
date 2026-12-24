package com.codewithmosh.store.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import com.codewithmosh.store.DTOs.CategoryDto;
import com.codewithmosh.store.DTOs.CategoryRequest;
import com.codewithmosh.store.mappers.CategoryMapper;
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
    private final CategoryMapper categoryMapper;
    private final CategoryService categoryService;

    @GetMapping
    public Iterable<CategoryDto> getAllCategories() {
        return categoryService.getAll()
                .stream()
                .map(categoryMapper::toDto)
                .toList();
    }

    @GetMapping("/{id}")
    public CategoryDto getCategoryById(@PathVariable Short id) {
        return categoryMapper.toDto(categoryService.getById(id));
    }

    @PostMapping
    public ResponseEntity<CategoryDto> postCategory(
            @Valid @RequestBody CategoryRequest request, UriComponentsBuilder uriComponentsBuilder) {
        var savedCategory = categoryService.create(request);

        var categoryDto = categoryMapper.toDto(savedCategory);
        var uri = uriComponentsBuilder.path("/categories/{id}").buildAndExpand(categoryDto.getId()).toUri();

        return ResponseEntity.created(uri).body(categoryDto);
    }

    @PutMapping("/{id}")
    public CategoryDto updateCategory(@PathVariable Short id, @Valid @RequestBody CategoryRequest entity) {
        return categoryMapper.toDto(categoryService.update(id, entity));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Short id) {
        categoryService.delete(id);
        return ResponseEntity.noContent().build();
    }

}
