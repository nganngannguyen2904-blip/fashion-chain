package com.fashionchain.repository;

import com.fashionchain.entity.ProductCareGuide;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductCareGuideRepository extends JpaRepository<ProductCareGuide, Long> {
    Optional<ProductCareGuide> findByProductId(Long productId);
}
