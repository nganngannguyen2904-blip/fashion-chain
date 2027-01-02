package com.fashionchain.repository;

import com.fashionchain.entity.CustomerOutfit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerOutfitRepository extends JpaRepository<CustomerOutfit, Long> {

    @EntityGraph(attributePaths = {"items", "items.product", "items.variant", "items.wardrobeItem"})
    List<CustomerOutfit> findByUserIdOrderByUpdatedAtDescIdDesc(Long userId);

    @EntityGraph(attributePaths = {"items", "items.product", "items.variant", "items.wardrobeItem"})
    Optional<CustomerOutfit> findWithItemsByIdAndUserId(Long id, Long userId);
}
