package com.fashionchain.repository;

import com.fashionchain.entity.ProductColor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductColorRepository extends JpaRepository<ProductColor, Long> {
    List<ProductColor> findByProductIdOrderBySortOrderAscIdAsc(Long productId);

    List<ProductColor> findByProductIdAndActiveTrueOrderBySortOrderAscIdAsc(Long productId);

    List<ProductColor> findByProductIdInAndActiveTrueOrderBySortOrderAscIdAsc(Collection<Long> productIds);

    Optional<ProductColor> findByProductIdAndColorCode(Long productId, String colorCode);

    Optional<ProductColor> findByIdAndProductId(Long id, Long productId);
}
