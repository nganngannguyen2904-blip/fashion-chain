package com.fashionchain.repository;

import com.fashionchain.entity.UserAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserAddressRepository extends JpaRepository<UserAddress, Long> {
    List<UserAddress> findByUserIdOrderByDefaultAddressDescCreatedAtDesc(Long userId);

    Optional<UserAddress> findByIdAndUserId(Long id, Long userId);

    Optional<UserAddress> findFirstByUserIdAndDefaultAddressTrue(Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update UserAddress a set a.defaultAddress = false where a.user.id = :userId")
    void clearDefault(@Param("userId") Long userId);
}
