package com.codewithmosh.store.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.codewithmosh.store.entities.Category;

public interface CategoryRepository extends JpaRepository<Category, Short> {
    List<Category> findAllByDeletedAtIsNull();

    Optional<Category> findByIdAndDeletedAtIsNull(Short id);
}
