package com.fashionchain.repository;

import com.fashionchain.entity.ReferralTransaction;
import com.fashionchain.entity.enums.ReferralStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReferralTransactionRepository extends JpaRepository<ReferralTransaction, Long> {

    boolean existsByRefereeId(Long refereeId);

    @EntityGraph(attributePaths = {"referrer", "referee", "qualifyingOrder"})
    Optional<ReferralTransaction> findByRefereeIdAndStatus(Long refereeId, ReferralStatus status);

    @EntityGraph(attributePaths = {"referrer", "referee", "qualifyingOrder"})
    Optional<ReferralTransaction> findByQualifyingOrderIdAndStatus(Long orderId, ReferralStatus status);

    @EntityGraph(attributePaths = {"referee", "qualifyingOrder"})
    List<ReferralTransaction> findByReferrerIdOrderByCreatedAtDesc(Long referrerId);

    @EntityGraph(attributePaths = {"referrer", "qualifyingOrder"})
    Optional<ReferralTransaction> findByRefereeId(Long refereeId);
}
