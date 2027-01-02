package com.fashionchain.repository;

import com.fashionchain.entity.Review;
import com.fashionchain.entity.enums.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @EntityGraph(attributePaths = {"user"})
    Page<Review> findByProductIdAndStatusOrderByCreatedAtDesc(Long productId, ReviewStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"product", "user", "order"})
    @Query("""
            select r from Review r
            where (:status is null or r.status = :status)
              and (:rating is null or r.rating = :rating)
              and (:kw is null or lower(r.product.name) like lower(concat('%', :kw, '%'))
                   or lower(r.user.fullName) like lower(concat('%', :kw, '%'))
                   or lower(coalesce(r.comment, '')) like lower(concat('%', :kw, '%')))
            order by r.createdAt desc
            """)
    Page<Review> adminSearch(@Param("status") ReviewStatus status, @Param("rating") Integer rating,
                             @Param("kw") String keyword, Pageable pageable);

    @EntityGraph(attributePaths = {"product", "order"})
    List<Review> findByUserIdOrderByCreatedAtDesc(Long userId);

    boolean existsByUserIdAndProductIdAndOrderId(Long userId, Long productId, Long orderId);

    @Query("""
            select r.product.id, avg(r.rating), count(r)
            from Review r
            where r.status = com.fashionchain.entity.enums.ReviewStatus.APPROVED
              and r.product.id in :ids
            group by r.product.id
            """)
    List<Object[]> ratingStatsByProducts(@Param("ids") Collection<Long> productIds);

    @Query("""
            select coalesce(avg(r.rating), 0), count(r)
            from Review r
            where r.product.id = :productId and r.status = com.fashionchain.entity.enums.ReviewStatus.APPROVED
            """)
    Object[] ratingSummary(@Param("productId") Long productId);
}
