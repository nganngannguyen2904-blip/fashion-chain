package com.fashionchain.repository;

import com.fashionchain.entity.ProductFitFeedback;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductFitFeedbackRepository extends JpaRepository<ProductFitFeedback, Long> {

    @EntityGraph(attributePaths = {"user"})
    List<ProductFitFeedback> findByProductIdOrderByCreatedAtDesc(Long productId);

    boolean existsByProductIdAndUserIdAndOrderId(Long productId, Long userId, Long orderId);
}
