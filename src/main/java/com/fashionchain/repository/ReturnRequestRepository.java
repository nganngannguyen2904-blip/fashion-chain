package com.fashionchain.repository;

import com.fashionchain.entity.ReturnRequest;
import com.fashionchain.entity.enums.ReturnStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {

    boolean existsByCode(String code);

    @EntityGraph(attributePaths = {"order", "user", "branch", "handledBy", "items", "items.orderItem", "items.orderItem.variant"})
    Optional<ReturnRequest> findDetailById(Long id);

    @EntityGraph(attributePaths = {"order", "branch", "items", "items.orderItem"})
    List<ReturnRequest> findByUserIdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"order", "user", "branch", "items"})
    @Query("""
            select rr from ReturnRequest rr
            where (:branchId is null or rr.branch.id = :branchId)
              and (:status is null or rr.status = :status)
            order by rr.createdAt desc, rr.id desc
            """)
    Page<ReturnRequest> adminSearch(@Param("branchId") Long branchId,
                                    @Param("status") ReturnStatus status,
                                    Pageable pageable);

    @Query("""
            select coalesce(sum(rr.refundAmount), 0)
            from ReturnRequest rr
            where rr.status = com.fashionchain.entity.enums.ReturnStatus.REFUNDED
              and (:branchId is null or rr.branch.id = :branchId)
              and rr.updatedAt >= :from and rr.updatedAt < :to
            """)
    BigDecimal refundedAmount(@Param("branchId") Long branchId, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
