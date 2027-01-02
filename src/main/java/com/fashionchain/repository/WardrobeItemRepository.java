package com.fashionchain.repository;

import com.fashionchain.entity.WardrobeItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WardrobeItemRepository extends JpaRepository<WardrobeItem, Long> {

    @EntityGraph(attributePaths = {"order", "product", "variant"})
    List<WardrobeItem> findByUserIdOrderByPurchasedAtDescIdDesc(Long userId);

    boolean existsByUserIdAndOrderItemId(Long userId, Long orderItemId);

    List<WardrobeItem> findByOrderId(Long orderId);

    Optional<WardrobeItem> findByIdAndUserId(Long id, Long userId);
}
