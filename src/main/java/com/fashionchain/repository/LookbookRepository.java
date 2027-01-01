package com.fashionchain.repository;

import com.fashionchain.entity.Lookbook;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LookbookRepository extends JpaRepository<Lookbook, Long> {

    @EntityGraph(attributePaths = {"items"})
    List<Lookbook> findAllByOrderByDisplayOrderAscIdDesc();

    @EntityGraph(attributePaths = {"items", "items.product", "items.product.category"})
    List<Lookbook> findByActiveTrueOrderByDisplayOrderAscIdDesc();

    @EntityGraph(attributePaths = {"items", "items.product", "items.product.category"})
    Optional<Lookbook> findBySlugAndActiveTrue(String slug);

    @EntityGraph(attributePaths = {"items", "items.product", "items.product.category"})
    Optional<Lookbook> findWithItemsById(Long id);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);
}
