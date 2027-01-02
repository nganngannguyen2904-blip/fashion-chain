package com.fashionchain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "store_branches")
@Getter @Setter @NoArgsConstructor
public class StoreBranch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Mã chi nhánh nội bộ (HN, HP, DN, HUE, SG-CENTRAL, SG-THAODIEN, CT) — không hiển thị thay tên thương mại ở storefront. */
    @Column(name = "branch_code", unique = true, length = 32)
    private String branchCode;

    @Column(nullable = false, length = 100)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;

    @Column(nullable = false)
    private String address;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String ward;

    @Column(length = 20)
    private String phone;

    @Column(length = 100)
    private String email;

    @Column(name = "manager_name", length = 100)
    private String managerName;

    @Column(name = "opening_hours", length = 100)
    private String openingHours;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "demo_location", nullable = false)
    private boolean demoLocation = true;

    @Column(name = "fulfillment_zone", length = 64)
    private String fulfillmentZone;

    @Column(name = "transfer_enabled", nullable = false)
    private boolean transferEnabled = true;

    @Column(nullable = false)
    private boolean active = true;
}
