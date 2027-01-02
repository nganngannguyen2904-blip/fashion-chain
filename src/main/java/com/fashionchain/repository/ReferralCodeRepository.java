package com.fashionchain.repository;

import com.fashionchain.entity.ReferralCode;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReferralCodeRepository extends JpaRepository<ReferralCode, Long> {

    Optional<ReferralCode> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"user"})
    Optional<ReferralCode> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);
}
