package com.fashionchain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transfer_policies")
@Getter @Setter @NoArgsConstructor
public class TransferPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "max_distance_km", nullable = false, precision = 8, scale = 2)
    private BigDecimal maxDistanceKm = BigDecimal.valueOf(30);

    @Column(name = "max_transit_minutes", nullable = false)
    private int maxTransitMinutes = 60;

    @Column(name = "max_transfer_cost", nullable = false, precision = 12, scale = 0)
    private BigDecimal maxTransferCost = BigDecimal.valueOf(150000);

    @Column(name = "require_same_zone", nullable = false)
    private boolean requireSameZone = true;

    @Column(name = "allow_cross_region_exception", nullable = false)
    private boolean allowCrossRegionException = true;

    @Column(name = "avg_speed_kmh", nullable = false, precision = 5, scale = 2)
    private BigDecimal avgSpeedKmh = BigDecimal.valueOf(25);

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
