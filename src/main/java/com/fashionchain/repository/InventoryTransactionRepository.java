package com.fashionchain.repository;

import com.fashionchain.entity.InventoryTransaction;
import com.fashionchain.entity.enums.InventoryTransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {

    @EntityGraph(attributePaths = {"branch", "variant", "variant.product", "actor"})
    @Query("""
            select t from InventoryTransaction t
            where (:branchId is null or t.branch.id = :branchId)
              and (:type is null or t.type = :type)
              and (:kw is null or lower(t.code) like lower(concat('%', :kw, '%'))
                   or lower(t.variant.sku) like lower(concat('%', :kw, '%'))
                   or lower(t.variant.product.name) like lower(concat('%', :kw, '%')))
            order by t.createdAt desc, t.id desc
            """)
    Page<InventoryTransaction> search(@Param("branchId") Long branchId,
                                      @Param("type") InventoryTransactionType type,
                                      @Param("kw") String keyword,
                                      Pageable pageable);
}
