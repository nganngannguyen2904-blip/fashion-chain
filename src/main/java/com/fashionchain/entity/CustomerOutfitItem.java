package com.fashionchain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "customer_outfit_items")
@Getter @Setter @NoArgsConstructor
public class CustomerOutfitItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "outfit_id", nullable = false)
    private CustomerOutfit outfit;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    private ProductVariant variant;

    /** Nếu khác null, món đồ này đến từ tủ đồ đã mua của khách (My Wardrobe). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wardrobe_item_id")
    private WardrobeItem wardrobeItem;

    @Column(name = "slot_label", nullable = false, length = 40)
    private String slotLabel = "ITEM";

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;

    public boolean isFromWardrobe() {
        return wardrobeItem != null;
    }
}
