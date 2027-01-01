package com.fashionchain.repository;

import com.fashionchain.dto.BranchRevenueView;
import com.fashionchain.entity.Order;
import com.fashionchain.entity.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @EntityGraph(attributePaths = "branch")
    Page<Order> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = "branch")
    Page<Order> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, OrderStatus status, Pageable pageable);

    Page<Order> findByBranchId(Long branchId, Pageable pageable);

    Optional<Order> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByBranchIdAndStatusIn(Long branchId, Collection<OrderStatus> statuses);

    long countByUserId(Long userId);

    @Query("select coalesce(sum(o.total), 0) from Order o where o.user.id = :userId and o.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED")
    BigDecimal totalSpentByUser(@Param("userId") Long userId);

    @Query("""
            select o from Order o join o.items oi join oi.variant v
            where o.user.id = :userId
              and o.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED
              and v.product.id = :productId
            order by o.createdAt desc
            """)
    List<Order> findCompletedOrdersContainingProduct(@Param("userId") Long userId, @Param("productId") Long productId);

    /** Chi tiết đơn: nạp sẵn dòng hàng, chi nhánh, khách để dùng ngoài transaction. */
    @EntityGraph(attributePaths = {"items", "items.variant", "items.variant.product", "branch", "user"})
    Optional<Order> findWithItemsById(Long id);

    /** Trang xử lý đơn; branchId/status null = không lọc. */
    @EntityGraph(attributePaths = {"branch", "user"})
    @Query("""
            select o from Order o
            where (:branchId is null or o.branch.id = :branchId)
              and (:status is null or o.status = :status)
            order by o.createdAt desc
            """)
    Page<Order> adminSearch(@Param("branchId") Long branchId, @Param("status") OrderStatus status, Pageable pageable);

    /** Tìm kiếm đơn nâng cao theo mã đơn, tên/email khách, ngày, trạng thái, chi nhánh. */
    @EntityGraph(attributePaths = {"branch", "user"})
    @Query("""
            select o from Order o
            where (:branchId is null or o.branch.id = :branchId)
              and (:status is null or o.status = :status)
              and (:kw is null or lower(o.code) like lower(concat('%', :kw, '%'))
                   or lower(o.shipName) like lower(concat('%', :kw, '%'))
                   or lower(o.shipPhone) like lower(concat('%', :kw, '%'))
                   or lower(o.user.email) like lower(concat('%', :kw, '%')))
              and (:from is null or o.createdAt >= :from)
              and (:to is null or o.createdAt < :to)
            order by o.createdAt desc
            """)
    Page<Order> adminSearchAdvanced(@Param("branchId") Long branchId, @Param("status") OrderStatus status,
                                    @Param("kw") String keyword, @Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to, Pageable pageable);

    /** Doanh thu chỉ tính đơn COMPLETED, trong khoảng [from, to). */
    @Query("""
            select b.id as branchId, b.name as branchName,
                   coalesce(sum(o.total - o.discountAmount), 0) as revenue, count(o) as orderCount
            from Order o join o.branch b
            where o.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED
              and o.createdAt >= :from and o.createdAt < :to
            group by b.id, b.name
            order by b.id
            """)
    List<BranchRevenueView> revenueByBranch(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** [tháng, doanh thu] của các tháng có đơn COMPLETED trong năm. */
    @Query("""
            select extract(month from o.createdAt), sum(o.total - o.discountAmount)
            from Order o
            where o.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED
              and extract(year from o.createdAt) = :year
              and (:branchId is null or o.branch.id = :branchId)
            group by extract(month from o.createdAt)
            """)
    List<Object[]> revenueByMonth(@Param("branchId") Long branchId, @Param("year") int year);

    /** [năm, doanh thu] theo năm. */
    @Query("""
            select extract(year from o.createdAt), sum(o.total - o.discountAmount)
            from Order o
            where o.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED
              and (:branchId is null or o.branch.id = :branchId)
            group by extract(year from o.createdAt)
            order by extract(year from o.createdAt)
            """)
    List<Object[]> revenueByYear(@Param("branchId") Long branchId);

    /** Đơn COMPLETED trong khoảng [from, to) để gom doanh thu theo ngày. */
    @Query("""
            select o from Order o
            where o.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED
              and (:branchId is null or o.branch.id = :branchId)
              and o.createdAt >= :from and o.createdAt < :to
            order by o.createdAt asc
            """)
    List<Order> findCompletedInRange(@Param("branchId") Long branchId,
                                     @Param("from") LocalDateTime from,
                                     @Param("to") LocalDateTime to);

    @Query("""
            select o.status, count(o) from Order o
            where (:branchId is null or o.branch.id = :branchId)
            group by o.status
            """)
    List<Object[]> statusCounts(@Param("branchId") Long branchId);

    /** Doanh thu theo danh mục [categoryName, revenue, unitsSold]. */
    @Query("""
            select c.name, coalesce(sum(oi.unitPrice * oi.quantity), 0), coalesce(sum(oi.quantity), 0)
            from OrderItem oi join oi.order o join oi.variant v join v.product p join p.category c
            where o.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED
              and (:branchId is null or o.branch.id = :branchId)
              and (:from is null or o.createdAt >= :from)
              and (:to is null or o.createdAt < :to)
            group by c.id, c.name
            order by sum(oi.unitPrice * oi.quantity) desc
            """)
    List<Object[]> revenueByCategory(@Param("branchId") Long branchId,
                                     @Param("from") LocalDateTime from,
                                     @Param("to") LocalDateTime to);

    /** Sản phẩm bán chạy [productId, productName, qty, revenue]. */
    @Query("""
            select p.id, p.name, coalesce(sum(oi.quantity), 0), coalesce(sum(oi.unitPrice * oi.quantity), 0)
            from OrderItem oi join oi.order o join oi.variant v join v.product p
            where o.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED
              and (:branchId is null or o.branch.id = :branchId)
              and (:from is null or o.createdAt >= :from)
              and (:to is null or o.createdAt < :to)
            group by p.id, p.name
            order by sum(oi.quantity) desc
            """)
    List<Object[]> topSellingProducts(@Param("branchId") Long branchId,
                                      @Param("from") LocalDateTime from,
                                      @Param("to") LocalDateTime to,
                                      Pageable pageable);

    /** Sản phẩm bán chậm (đang bán nhưng ít lượt mua nhất) [productId, productName, qty]. */
    @Query("""
            select p.id, p.name,
                   coalesce((select sum(oi.quantity) from OrderItem oi join oi.order o join oi.variant v
                             where v.product = p and o.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED
                               and (:branchId is null or o.branch.id = :branchId)), 0)
            from Product p
            where p.active = true
            order by 3 asc, p.id asc
            """)
    List<Object[]> slowMovingProducts(@Param("branchId") Long branchId, Pageable pageable);

    /** Thống kê mua hàng theo khách [userId, orderCount, totalSpent]. */
    @Query("""
            select o.user.id, count(o),
                   coalesce(sum(case when o.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED then (o.total - o.discountAmount) else 0 end), 0)
            from Order o
            where o.user.id in :userIds
            group by o.user.id
            """)
    List<Object[]> customerStats(@Param("userIds") Collection<Long> userIds);

    @Query("""
            select oi.productName, sum(oi.quantity)
            from OrderItem oi join oi.order o
            where o.user.id = :userId and o.status = com.fashionchain.entity.enums.OrderStatus.COMPLETED
            group by oi.productName
            order by sum(oi.quantity) desc
            """)
    List<Object[]> topProductsForCustomer(@Param("userId") Long userId, Pageable pageable);
}
