package com.fashionchain.repository;

import com.fashionchain.entity.Product;
import com.fashionchain.entity.enums.ProductGender;
import com.fashionchain.entity.enums.ProductStyle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @EntityGraph(attributePaths = {"category", "variants"})
    Optional<Product> findWithVariantsBySlugAndActiveTrue(String slug);

    @EntityGraph(attributePaths = {"category", "variants"})
    Optional<Product> findWithVariantsById(Long id);

    @EntityGraph(attributePaths = {"category", "variants"})
    Page<Product> findByActiveTrueOrderByIdDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"category", "variants"})
    Page<Product> findByActiveTrueAndCategoryIdOrderByIdDesc(Long categoryId, Pageable pageable);

    boolean existsBySlug(String slug);

    boolean existsByCategoryId(Long categoryId);

    long countByActiveTrue();

    /** keyword, categoryId null = bỏ qua điều kiện đó. */
    @EntityGraph(attributePaths = "category")
    @Query("""
            select p from Product p
            where p.active = true
              and (:categoryId is null or p.category.id = :categoryId)
              and (:keyword is null or lower(p.name) like lower(concat('%', :keyword, '%')))
            """)
    Page<Product> search(@Param("keyword") String keyword, @Param("categoryId") Long categoryId, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    List<Product> findTop8ByActiveTrueAndFeaturedTrueOrderByIdDesc();

    @EntityGraph(attributePaths = "category")
    List<Product> findTop8ByActiveTrueAndCategoryIdAndIdNotOrderByIdDesc(Long categoryId, Long excludeProductId);

    @EntityGraph(attributePaths = "category")
    @Query("""
            select p from Product p
            where p.active = true
              and lower(p.name) like lower(concat('%', :keyword, '%'))
            order by p.id desc
            """)
    List<Product> suggest(@Param("keyword") String keyword, Pageable pageable);

    String FILTER_WHERE = """
            where p.active = true
              and (:categoryId is null or p.category.id = :categoryId)
              and (:keyword is null or lower(p.name) like lower(concat('%', :keyword, '%')))
              and (:style is null or p.style = :style)
              and (:gender is null
                   or p.gender = :gender
                   or (:gender in (com.fashionchain.entity.enums.ProductGender.MALE, com.fashionchain.entity.enums.ProductGender.FEMALE)
                       and p.gender = com.fashionchain.entity.enums.ProductGender.UNISEX))
              and (:minPrice is null or p.price >= :minPrice)
              and (:maxPrice is null or p.price <= :maxPrice)
              and (:onSale is null or :onSale = false or (p.originalPrice is not null and p.originalPrice > p.price))
              and (((:branchId is null and :size is null and :color is null) and (:inStockOnly is null or :inStockOnly = false))
                   or exists (
                    select 1 from BranchInventory inv join inv.variant v
                    where v.product = p and inv.quantity > 0 and inv.branch.active = true
                      and (:branchId is null or inv.branch.id = :branchId)
                      and (:size is null or v.size = :size)
                      and (:color is null or v.color = :color)))
            """;

    /** Trang /products: lọc + sắp xếp (sort: new, sold, priceAsc, priceDesc, nameAsc). */
    @EntityGraph(attributePaths = "category")
    @Query(value = "select p from Product p " + FILTER_WHERE + """
            order by
              case when :sort = 'sold' then (select coalesce(sum(i.quantity), 0) from OrderItem i
                    where i.variant.product = p and i.order.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED) end desc,
              case when :sort = 'priceAsc' then p.price end asc,
              case when :sort = 'priceDesc' then p.price end desc,
              case when :sort = 'nameAsc' then p.name end asc,
              p.id desc
            """, countQuery = "select count(p) from Product p " + FILTER_WHERE)
    Page<Product> filter(@Param("keyword") String keyword, @Param("categoryId") Long categoryId,
                         @Param("branchId") Long branchId, @Param("minPrice") BigDecimal minPrice,
                         @Param("maxPrice") BigDecimal maxPrice, @Param("size") String size,
                         @Param("color") String color, @Param("onSale") Boolean onSale,
                         @Param("inStockOnly") Boolean inStockOnly, @Param("style") ProductStyle style,
                         @Param("gender") ProductGender gender, @Param("sort") String sort, Pageable pageable);

    /** Trang quản trị: gồm cả sản phẩm đang ẩn. */
    @EntityGraph(attributePaths = "category")
    @Query("""
            select p from Product p
            where (:keyword is null or lower(p.name) like lower(concat('%', :keyword, '%')))
              and (:categoryId is null or p.category.id = :categoryId)
              and (:active is null or p.active = :active)
            """)
    Page<Product> adminSearch(@Param("keyword") String keyword, @Param("categoryId") Long categoryId,
                              @Param("active") Boolean active, Pageable pageable);

    /** [productId, tổng số lượng] trong các đơn đã hoàn tất. */
    @Query("""
            select v.product.id, sum(i.quantity) from OrderItem i join i.variant v
            where i.order.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED and v.product.id in :ids
            group by v.product.id
            """)
    List<Object[]> soldByProduct(@Param("ids") Collection<Long> ids);

    /** [productId, số chi nhánh đang hoạt động còn ít nhất một biến thể]. */
    @Query("""
            select v.product.id, count(distinct inv.branch.id) from BranchInventory inv join inv.variant v
            where inv.quantity > 0 and inv.branch.active = true and v.product.id in :ids
            group by v.product.id
            """)
    List<Object[]> branchesInStock(@Param("ids") Collection<Long> ids);
}
