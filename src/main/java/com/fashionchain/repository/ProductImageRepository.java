package com.fashionchain.repository;

import com.fashionchain.entity.ProductImage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    @EntityGraph(attributePaths = "productColor")
    List<ProductImage> findByProductIdOrderByPrimaryImageDescSortOrderAscIdAsc(Long productId);

    @EntityGraph(attributePaths = "productColor")
    List<ProductImage> findByProductIdAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(Long productId);

    @EntityGraph(attributePaths = "productColor")
    List<ProductImage> findByProductIdAndProductColorIdAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(
            Long productId, Long productColorId);

    List<ProductImage> findByProductIdAndProductColorIsNullAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(
            Long productId);

    @EntityGraph(attributePaths = "productColor")
    List<ProductImage> findByProductIdInOrderByPrimaryImageDescSortOrderAscIdAsc(Collection<Long> productIds);

    @EntityGraph(attributePaths = "productColor")
    List<ProductImage> findByProductIdInAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(Collection<Long> productIds);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ProductImage i set i.primaryImage = false where i.product.id = :productId and i.productColor is null")
    void clearPrimaryForGeneral(@Param("productId") Long productId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ProductImage i set i.primaryImage = false where i.product.id = :productId and i.productColor.id = :colorId")
    void clearPrimaryForColor(@Param("productId") Long productId, @Param("colorId") Long colorId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ProductImage i set i.primaryImage = false where i.product.id = :productId")
    void clearPrimary(@Param("productId") Long productId);
}
