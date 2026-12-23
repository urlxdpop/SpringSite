package com.codewithmosh.store.services;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.codewithmosh.store.DTOs.CategoryDto;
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

    @Transactional
    public Category update(Byte id, CategoryDto dto) {
        var category = categoryRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Category " + id));

        categoryMapper.update(dto, category);
        return category;
    }

    @Transactional
    public void delete(Byte id) {
        var category = categoryRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Category " + id));
        var now = Instant.now();
        category.setDeletedAt(now);
        productRepository.softDeleteByCategoryId(id, now);
    }
}
