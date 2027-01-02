package com.fashionchain.repository;

import com.fashionchain.entity.StockTransfer;
import com.fashionchain.entity.enums.TransferStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StockTransferRepository extends JpaRepository<StockTransfer, Long> {

    boolean existsByCode(String code);

    @EntityGraph(attributePaths = {"sourceBranch", "targetBranch", "createdBy", "approvedBy", "dispatchedBy", "receivedBy",
            "items", "items.variant", "items.variant.product"})
    Optional<StockTransfer> findDetailById(Long id);

    @EntityGraph(attributePaths = {"sourceBranch", "targetBranch", "createdBy", "items"})
    @Query("""
            select st from StockTransfer st
            where (:branchId is null or st.sourceBranch.id = :branchId or st.targetBranch.id = :branchId)
              and (:status is null or st.status = :status)
            order by st.createdAt desc, st.id desc
            """)
    Page<StockTransfer> search(@Param("branchId") Long branchId,
                               @Param("status") TransferStatus status,
                               Pageable pageable);

    long countByStatus(TransferStatus status);

    /** Chuyển trạng thái nguyên tử chống cộng/trừ kho lặp khi 2 request gửi đồng thời. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update StockTransfer st set st.status = :target, st.version = st.version + 1 where st.id = :id and st.status = :expected")
    int transitionStatus(@Param("id") Long id, @Param("expected") TransferStatus expected, @Param("target") TransferStatus target);
}
