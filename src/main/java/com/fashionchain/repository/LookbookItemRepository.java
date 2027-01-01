package com.fashionchain.repository;

import com.fashionchain.entity.LookbookItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LookbookItemRepository extends JpaRepository<LookbookItem, Long> {
}
