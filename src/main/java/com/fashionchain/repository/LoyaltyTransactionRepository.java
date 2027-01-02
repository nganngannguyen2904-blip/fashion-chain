package com.fashionchain.repository;

import com.fashionchain.entity.LoyaltyTransaction;
import com.fashionchain.entity.enums.LoyaltyTransactionType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LoyaltyTransactionRepository extends JpaRepository<LoyaltyTransaction, Long> {

    @EntityGraph(attributePaths = {"order"})
    List<LoyaltyTransaction> findTop30ByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    boolean existsByOrderIdAndType(Long orderId, LoyaltyTransactionType type);

    Optional<LoyaltyTransaction> findFirstByOrderIdAndType(Long orderId, LoyaltyTransactionType type);
}
