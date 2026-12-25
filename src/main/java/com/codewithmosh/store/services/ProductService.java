package com.codewithmosh.store.services;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.codewithmosh.store.DTOs.ProductRequest;
import com.codewithmosh.store.entities.Category;
import com.codewithmosh.store.entities.Product;
import com.codewithmosh.store.exceptions.InvalidReferenceException;
import com.codewithmosh.store.exceptions.NotFoundException;
import com.codewithmosh.store.mappers.ProductMapper;
import com.codewithmosh.store.repositories.CategoryRepository;
import com.codewithmosh.store.repositories.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;

    @Transactional(readOnly = true)
    public Page<Product> getAll(Short categoryId, Pageable pageable) {
        return categoryId == null
                ? productRepository.findAllByDeletedAtIsNull(pageable)
                : productRepository.findByCategoryIdAndDeletedAtIsNull(categoryId, pageable);
    }

    @Transactional(readOnly = true)
    public Product getById(Long id) {
        return productRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Product " + id));
    }

    @Transactional
    public Product create(ProductRequest request) {
        var product = productMapper.toEntity(request);

        Category category = null;
        if (request.categoryId() != null) {
            category = categoryRepository.findByIdAndDeletedAtIsNull(request.categoryId())
                    .orElseThrow(() -> new InvalidReferenceException("Category " + request.categoryId()));        
        }

        product.setCategory(category);
        return productRepository.save(product);
    }

    @Transactional
    public Product update(Long id, ProductRequest request) {
        var product = productRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Product " + id));

        Category category = null;
        if (request.categoryId() != null) {
            category = categoryRepository.findByIdAndDeletedAtIsNull(request.categoryId())
                    .orElseThrow(() -> new InvalidReferenceException("Category " + request.categoryId()));
        }

        productMapper.update(request, product);
        product.setCategory(category);
        return product;
    }

    @Transactional
    public void delete(Long id) {
        var product = productRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Product " + id));

        product.setDeletedAt(Instant.now());
    }
}