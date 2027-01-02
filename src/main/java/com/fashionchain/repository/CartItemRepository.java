package com.fashionchain.repository;

import com.fashionchain.entity.CartItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    @EntityGraph(attributePaths = {"variant", "variant.product", "branch"})
    List<CartItem> findByUserIdOrderByIdAsc(Long userId);

    default List<CartItem> findByUserId(Long userId) {
        return findByUserIdOrderByIdAsc(userId);
    }

    long countByUserId(Long userId);

    Optional<CartItem> findByUserIdAndVariantId(Long userId, Long variantId);

    @Modifying
    @Query("delete from CartItem c where c.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
