package com.codewithmosh.store.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.codewithmosh.store.entities.Product;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @EntityGraph(attributePaths = "category")
    List<Product> findByCategoryId(Short categoryId);

    @EntityGraph(attributePaths = "category")
    @Query("SELECT p FROM Product p")
    List<Product> findAllWithCategory();

    @EntityGraph(attributePaths = "category")
    Page<Product> findAllByDeletedAtIsNull(Pageable pageable);

    @EntityGraph(attributePaths = "category")
    List<Product> findByCategoryIdAndDeletedAtIsNull(Short categoryId);

    Optional<Product> findByIdAndDeletedAtIsNull(Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Product p set p.deletedAt = :at where p.category.id = :categoryId and p.deletedAt is null")
    int softDeleteByCategoryId(@Param("categoryId") Short categoryId, @Param("at") Instant at);
}
