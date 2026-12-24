package com.codewithmosh.store.controllers;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import com.codewithmosh.store.DTOs.ProductDto;
import com.codewithmosh.store.DTOs.ProductRequest;
import com.codewithmosh.store.mappers.ProductMapper;
import com.codewithmosh.store.services.ProductService;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;

@RestController
@AllArgsConstructor
@RequestMapping("/products")
public class ProductController {
    private final ProductMapper productMapper;
    private final ProductService productService;

    @GetMapping
    public PagedModel<ProductDto> getAll(
            @RequestParam(required = false) Short categoryId,
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(productService.getAll(categoryId, pageable).map(productMapper::toDto));
    }

    @GetMapping("/{id}")
    public ProductDto getProductById(
        @PathVariable Long id) {
        return productMapper.toDto(productService.getById(id));
    }

    @PostMapping
    public ResponseEntity<ProductDto> createProduct(
            @Valid @RequestBody ProductRequest request,
            UriComponentsBuilder uriComponentsBuilder) {
        var savedProduct = productService.create(request);

        var productDto = productMapper.toDto(savedProduct);
        var uri = uriComponentsBuilder.path("/products/{id}").buildAndExpand(savedProduct.getId()).toUri();

        return ResponseEntity.created(uri).body(productDto);
    }

    @PutMapping("/{id}")
    public ProductDto updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productMapper.toDto(productService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
