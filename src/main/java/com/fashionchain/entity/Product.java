package com.fashionchain.entity;

import com.fashionchain.entity.enums.ProductGender;
import com.fashionchain.entity.enums.ProductStyle;
import com.fashionchain.entity.enums.SizeGuideType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
@Getter @Setter @NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal price;

    @Column(name = "original_price", precision = 12, scale = 0)
    private BigDecimal originalPrice;

    @Column(length = 200)
    private String material;

    @Enumerated(EnumType.STRING)
    @Column(name = "size_guide_type", nullable = false, length = 20)
    private SizeGuideType sizeGuideType = SizeGuideType.TOP;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductStyle style = ProductStyle.BASIC;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ProductGender gender = ProductGender.UNISEX;

    @Column(nullable = false)
    private boolean featured = false;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "image_public_id")
    private String imagePublicId;

    @Column(nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ProductVariant> variants = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<ProductImage> images = new ArrayList<>();

    public boolean isOnSale() {
        return originalPrice != null && originalPrice.compareTo(price) > 0;
    }

    public int getDiscountPercent() {
        if (!isOnSale()) return 0;
        return originalPrice.subtract(price)
                .multiply(BigDecimal.valueOf(100))
                .divide(originalPrice, 0, java.math.RoundingMode.HALF_UP)
                .intValue();
    }

    public void addVariant(ProductVariant variant) {
        variant.setProduct(this);
        variants.add(variant);
    }
}
