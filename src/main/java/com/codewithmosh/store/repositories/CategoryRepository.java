package com.codewithmosh.store.repositories;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.codewithmosh.store.entities.Category;

public interface CategoryRepository extends JpaRepository<Category, Byte> {
    @EntityGraph(attributePaths = "category")
    Page<Category> findAllByDeletedAtIsNull(Pageable pageable);

    Optional<Category> findByIdAndDeletedAtIsNull(Byte id);
}
