package com.fashionchain.repository;

import com.fashionchain.entity.Region;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegionRepository extends JpaRepository<Region, Long> {
    List<Region> findAllByOrderByDisplayOrderAscIdAsc();
    List<Region> findByActiveTrueOrderByDisplayOrderAscIdAsc();
    Optional<Region> findByRegionCodeIgnoreCase(String regionCode);
}
