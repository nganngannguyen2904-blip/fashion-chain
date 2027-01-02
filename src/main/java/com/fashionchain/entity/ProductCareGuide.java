package com.fashionchain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "product_care_guides")
@Getter @Setter @NoArgsConstructor
public class ProductCareGuide {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, unique = true)
    private Product product;

    @Column(length = 300)
    private String composition;

    @Column(name = "washing_guide", length = 400)
    private String washingGuide;

    @Column(name = "drying_guide", length = 400)
    private String dryingGuide;

    @Column(name = "ironing_guide", length = 400)
    private String ironingGuide;

    @Column(name = "storage_guide", length = 400)
    private String storageGuide;

    @Column(name = "usage_notes", length = 400)
    private String usageNotes;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
