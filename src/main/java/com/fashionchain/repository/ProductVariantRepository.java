package com.fashionchain.repository;

import com.fashionchain.entity.ProductVariant;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {
    boolean existsBySku(String sku);

    List<ProductVariant> findByProductIdIn(Collection<Long> productIds);

    @EntityGraph(attributePaths = "product")
    @Query("select v from ProductVariant v join v.product p where p.active = true order by p.name, v.color, v.size")
    List<ProductVariant> findAllActiveWithProduct();

    @Query("select distinct v.color from ProductVariant v where v.product.active = true order by v.color")
    List<String> activeColors();

    @Query("select distinct v.size from ProductVariant v where v.product.active = true")
    List<String> activeSizes();
}
