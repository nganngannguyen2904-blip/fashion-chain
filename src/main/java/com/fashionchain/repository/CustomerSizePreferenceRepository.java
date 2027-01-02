package com.fashionchain.repository;

import com.fashionchain.entity.CustomerSizePreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerSizePreferenceRepository extends JpaRepository<CustomerSizePreference, Long> {

    List<CustomerSizePreference> findByUserIdOrderByCategoryGroupAsc(Long userId);

    Optional<CustomerSizePreference> findByUserIdAndCategoryGroup(Long userId, String categoryGroup);
}
