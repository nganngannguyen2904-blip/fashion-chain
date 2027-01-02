package com.fashionchain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Màu sắc thuộc về từng sản phẩm riêng biệt (sinh động từ các ProductVariant của sản phẩm).
 * Khóa liên kết rõ ràng giữa Product, ProductVariant và ProductImage.
 */
@Entity
@Table(name = "product_colors")
@Getter @Setter @NoArgsConstructor
public class ProductColor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    /** Mã chuẩn hóa (slug không dấu viết thường), duy nhất trong phạm vi product_id. */
    @Column(name = "color_code", nullable = false, length = 60)
    private String colorCode;

    /** Tên hiển thị của màu (vd: Đen, Trắng, Xanh navy, Tím pastel...). */
    @Column(name = "display_name", nullable = false, length = 50)
    private String displayName;

    /** Mã màu HEX tùy chọn (vd: #1C1C1C) để hiển thị swatch. */
    @Column(name = "hex_code", length = 16)
    private String hexCode;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;

    @Column(nullable = false)
    private boolean active = true;
}
