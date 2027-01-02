package com.fashionchain.repository;

import com.fashionchain.entity.SavedVoucher;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedVoucherRepository extends JpaRepository<SavedVoucher, Long> {

    List<SavedVoucher> findByUserIdOrderBySavedAtDesc(Long userId);

    Optional<SavedVoucher> findByUserIdAndVoucherCode(Long userId, String voucherCode);

    void deleteByUserIdAndVoucherCode(Long userId, String voucherCode);
}
