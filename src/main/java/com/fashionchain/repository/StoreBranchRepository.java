package com.fashionchain.repository;

import com.fashionchain.entity.StoreBranch;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StoreBranchRepository extends JpaRepository<StoreBranch, Long> {

    @EntityGraph(attributePaths = "region")
    List<StoreBranch> findByActiveTrueOrderByIdAsc();

    @EntityGraph(attributePaths = "region")
    List<StoreBranch> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "region")
    List<StoreBranch> findByRegionIdOrderByIdAsc(Long regionId);

    @EntityGraph(attributePaths = "region")
    Optional<StoreBranch> findWithRegionById(Long id);

    boolean existsByBranchCodeIgnoreCase(String branchCode);

    boolean existsByBranchCodeIgnoreCaseAndIdNot(String branchCode, Long id);
}
