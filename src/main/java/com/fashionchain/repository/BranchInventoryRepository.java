package com.fashionchain.repository;

import com.fashionchain.entity.BranchInventory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BranchInventoryRepository extends JpaRepository<BranchInventory, Long> {
    Optional<BranchInventory> findByVariantIdAndBranchId(Long variantId, Long branchId);

    List<BranchInventory> findByVariantId(Long variantId);

    List<BranchInventory> findByVariantProductId(Long productId);

    List<BranchInventory> findByVariantIdIn(Collection<Long> variantIds);

    /** Tổng tồn một biến thể ở các chi nhánh đang hoạt động. */
    @Query("select coalesce(sum(i.quantity), 0) from BranchInventory i where i.variant.id = :variantId and i.branch.active = true")
    int totalActiveStock(@Param("variantId") Long variantId);

    @Query("select coalesce(sum(i.quantity), 0) from BranchInventory i where (:branchId is null or i.branch.id = :branchId)")
    long totalStock(@Param("branchId") Long branchId);

    @Query("select count(i) from BranchInventory i where (:branchId is null or i.branch.id = :branchId) and i.quantity > 0 and i.quantity <= i.lowStockThreshold")
    long countLowStock(@Param("branchId") Long branchId);

    @Query("select count(i) from BranchInventory i where (:branchId is null or i.branch.id = :branchId) and i.quantity = 0")
    long countOutOfStock(@Param("branchId") Long branchId);

    /** Trang tồn kho của một chi nhánh, tìm theo tên sản phẩm hoặc SKU. */
    @Query(value = """
            select i from BranchInventory i join fetch i.variant v join fetch v.product p join fetch i.branch b
            where i.branch.id = :branchId
              and (:kw is null or lower(p.name) like lower(concat('%', :kw, '%')) or lower(v.sku) like lower(concat('%', :kw, '%')))
            order by p.id, v.id
            """,
            countQuery = """
            select count(i) from BranchInventory i join i.variant v join v.product p
            where i.branch.id = :branchId
              and (:kw is null or lower(p.name) like lower(concat('%', :kw, '%')) or lower(v.sku) like lower(concat('%', :kw, '%')))
            """)
    Page<BranchInventory> searchByBranch(@Param("branchId") Long branchId, @Param("kw") String keyword, Pageable pageable);

    /** Tìm tồn kho toàn chuỗi hoặc theo chi nhánh + lọc trạng thái (ALL, LOW, OUT). */
    @Query(value = """
            select i from BranchInventory i join fetch i.variant v join fetch v.product p join fetch i.branch b
            where (:branchId is null or b.id = :branchId)
              and (:kw is null or lower(p.name) like lower(concat('%', :kw, '%')) or lower(v.sku) like lower(concat('%', :kw, '%')))
              and (:stockFilter is null or :stockFilter = 'ALL'
                   or (:stockFilter = 'LOW' and i.quantity > 0 and i.quantity <= i.lowStockThreshold)
                   or (:stockFilter = 'OUT' and i.quantity = 0)
                   or (:stockFilter = 'ALERT' and i.quantity <= i.lowStockThreshold))
            order by i.quantity asc, b.id asc, p.id asc, v.id asc
            """,
            countQuery = """
            select count(i) from BranchInventory i join i.variant v join v.product p join i.branch b
            where (:branchId is null or b.id = :branchId)
              and (:kw is null or lower(p.name) like lower(concat('%', :kw, '%')) or lower(v.sku) like lower(concat('%', :kw, '%')))
              and (:stockFilter is null or :stockFilter = 'ALL'
                   or (:stockFilter = 'LOW' and i.quantity > 0 and i.quantity <= i.lowStockThreshold)
                   or (:stockFilter = 'OUT' and i.quantity = 0)
                   or (:stockFilter = 'ALERT' and i.quantity <= i.lowStockThreshold))
            """)
    Page<BranchInventory> searchAdvanced(@Param("branchId") Long branchId, @Param("kw") String keyword,
                                         @Param("stockFilter") String stockFilter, Pageable pageable);

    @Query("""
            select i from BranchInventory i join fetch i.variant v join fetch v.product p join fetch i.branch b
            where (:branchId is null or b.id = :branchId)
              and i.quantity <= i.lowStockThreshold
            order by i.quantity asc, b.id asc
            """)
    List<BranchInventory> findLowStockAlerts(@Param("branchId") Long branchId, Pageable pageable);

    /**
     * Trừ kho nguyên tử: chỉ trừ khi còn đủ. Trả về 0 nếu thiếu hàng
     * (hai người mua cùng lúc thì chỉ một người thành công).
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update BranchInventory i set i.quantity = i.quantity - :qty
            where i.branch.id = :branchId and i.variant.id = :variantId and i.quantity >= :qty
            """)
    int decreaseStock(@Param("branchId") Long branchId, @Param("variantId") Long variantId, @Param("qty") int qty);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update BranchInventory i set i.quantity = i.quantity + :qty
            where i.branch.id = :branchId and i.variant.id = :variantId
            """)
    int increaseStock(@Param("branchId") Long branchId, @Param("variantId") Long variantId, @Param("qty") int qty);
}
