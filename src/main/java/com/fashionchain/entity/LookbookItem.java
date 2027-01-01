package com.fashionchain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "lookbook_items", uniqueConstraints = {
        @UniqueConstraint(name = "uq_lookbook_product", columnNames = {"lookbook_id", "product_id"})
})
@Getter @Setter @NoArgsConstructor
public class LookbookItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lookbook_id", nullable = false)
    private Lookbook lookbook;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "styling_note", length = 255)
    private String stylingNote;

    @Column(name = "hotspot_x", nullable = false)
    private int hotspotX = 50;

    @Column(name = "hotspot_y", nullable = false)
    private int hotspotY = 50;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;
}
