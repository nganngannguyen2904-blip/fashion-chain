package com.fashionchain.repository;

import com.fashionchain.entity.CustomerSearchHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomerSearchHistoryRepository extends JpaRepository<CustomerSearchHistory, Long> {

    List<CustomerSearchHistory> findTop20ByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    void deleteByUserId(Long userId);
}
