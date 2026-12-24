package com.codewithmosh.store.services;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.codewithmosh.store.DTOs.CategoryRequest;
import com.codewithmosh.store.entities.Category;
import com.codewithmosh.store.exceptions.NotFoundException;
import com.codewithmosh.store.mappers.CategoryMapper;
import com.codewithmosh.store.repositories.CategoryRepository;
import com.codewithmosh.store.repositories.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<Category> getAll() {
        return categoryRepository.findAllByDeletedAtIsNull();
    }

    @Transactional(readOnly = true)
    public Category getById(Short id) {
        return categoryRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Category " + id));
    }

    @Transactional
    public Category create(CategoryRequest dto) {
        var category = categoryMapper.toEntity(dto);
        return categoryRepository.save(category);
    }

    @Transactional
    public Category update(Short id, CategoryRequest dto) {
        var category = categoryRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Category " + id));

        categoryMapper.update(dto, category);
        return category;
    }

    @Transactional
    public void delete(Short id) {
        var category = categoryRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Category " + id));
        var now = Instant.now();
        category.setDeletedAt(now);
        productRepository.softDeleteByCategoryId(id, now);
    }
}
