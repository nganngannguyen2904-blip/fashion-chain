package com.fashionchain.entity;

import com.fashionchain.entity.enums.DiscountType;
import com.fashionchain.entity.enums.VoucherScope;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Entity
@Table(name = "vouchers")
@Getter @Setter @NoArgsConstructor
public class Voucher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 20)
    private DiscountType discountType = DiscountType.PERCENT;

    @Column(name = "discount_value", nullable = false, precision = 12, scale = 0)
    private BigDecimal discountValue;

    @Column(name = "min_order_amount", nullable = false, precision = 12, scale = 0)
    private BigDecimal minOrderAmount = BigDecimal.ZERO;

    @Column(name = "max_discount", precision = 12, scale = 0)
    private BigDecimal maxDiscount;

    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private LocalDateTime endAt;

    @Column(name = "max_uses")
    private Integer maxUses;

    @Column(name = "used_count", nullable = false)
    private int usedCount = 0;

    @Column(name = "per_user_limit", nullable = false)
    private int perUserLimit = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 20)
    private VoucherScope scopeType = VoucherScope.ALL;

    @Column(name = "scope_id")
    private Long scopeId;

    @Column(nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public BigDecimal calculateDiscount(BigDecimal eligibleAmount) {
        if (discountType == DiscountType.FREESHIP) {
            return BigDecimal.ZERO;
        }
        if (eligibleAmount == null || eligibleAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal discount;
        if (discountType == DiscountType.PERCENT) {
            discount = eligibleAmount.multiply(discountValue)
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
            if (maxDiscount != null && discount.compareTo(maxDiscount) > 0) {
                discount = maxDiscount;
            }
        } else {
            discount = discountValue;
        }
        return discount.min(eligibleAmount).max(BigDecimal.ZERO);
    }

    /** Tính mức giảm phí vận chuyển cho voucher loại FREESHIP (không vượt phí giao hàng và mức giảm tối đa). */
    public BigDecimal calculateShippingDiscount(BigDecimal shippingFee) {
        if (discountType != DiscountType.FREESHIP || shippingFee == null || shippingFee.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal cap = discountValue != null && discountValue.compareTo(BigDecimal.ZERO) > 0
                ? discountValue
                : shippingFee;
        if (maxDiscount != null && maxDiscount.compareTo(BigDecimal.ZERO) > 0) {
            cap = cap.min(maxDiscount);
        }
        return shippingFee.min(cap).max(BigDecimal.ZERO);
    }

    public boolean isCurrentlyValid() {
        LocalDateTime now = LocalDateTime.now();
        return active
                && !now.isBefore(startAt)
                && !now.isAfter(endAt)
                && (maxUses == null || usedCount < maxUses);
    }
}
