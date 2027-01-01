package com.fashionchain.entity;

import com.fashionchain.entity.enums.DeliveryMethod;
import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.entity.enums.PaymentMethod;
import com.fashionchain.entity.enums.PaymentStatus;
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
@Table(name = "orders")
@Getter @Setter @NoArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private StoreBranch branch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    /** Tiền hàng (doanh thu thống kê dùng cột này). */
    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal total;

    @Column(name = "shipping_fee", nullable = false, precision = 12, scale = 0)
    private BigDecimal shippingFee = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 0)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "voucher_code", length = 50)
    private String voucherCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_method", nullable = false, length = 20)
    private DeliveryMethod deliveryMethod = DeliveryMethod.STANDARD;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private PaymentMethod paymentMethod = PaymentMethod.COD;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    @Column(name = "tracking_code", length = 60)
    private String trackingCode;

    @Column(name = "ship_name", nullable = false, length = 100)
    private String shipName;

    @Column(name = "ship_phone", nullable = false, length = 20)
    private String shipPhone;

    @Column(name = "ship_address", nullable = false)
    private String shipAddress;

    @Column(length = 500)
    private String note;

    // NẾP Gift Mode
    @Column(name = "is_gift", nullable = false)
    private boolean gift = false;

    @Column(name = "gift_recipient_name", length = 120)
    private String giftRecipientName;

    @Column(name = "gift_recipient_phone", length = 20)
    private String giftRecipientPhone;

    @Column(name = "gift_message", length = 500)
    private String giftMessage;

    @Column(name = "gift_wrap", nullable = false)
    private boolean giftWrap = false;

    @Column(name = "gift_wrap_fee", nullable = false, precision = 12, scale = 0)
    private BigDecimal giftWrapFee = BigDecimal.ZERO;

    @Column(name = "hide_price_on_slip", nullable = false)
    private boolean hidePriceOnSlip = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderItem> items = new ArrayList<>();

    /** Khách phải trả = max(0, tiền hàng - giảm giá) + phí vận chuyển + phí gói quà. */
    public BigDecimal getGrandTotal() {
        BigDecimal disc = discountAmount == null ? BigDecimal.ZERO : discountAmount;
        BigDecimal net = total.subtract(disc);
        if (net.compareTo(BigDecimal.ZERO) < 0) {
            net = BigDecimal.ZERO;
        }
        BigDecimal ship = shippingFee == null ? BigDecimal.ZERO : shippingFee;
        BigDecimal wrap = giftWrapFee == null ? BigDecimal.ZERO : giftWrapFee;
        return net.add(ship).add(wrap);
    }

    /** Đơn VNPay chưa trả tiền và chưa hủy: khách được thanh toán lại. */
    public boolean isPayable() {
        return paymentMethod == PaymentMethod.VNPAY && status != OrderStatus.CANCELLED
                && (paymentStatus == PaymentStatus.UNPAID || paymentStatus == PaymentStatus.FAILED);
    }

    public void addItem(OrderItem item) {
        item.setOrder(this);
        items.add(item);
    }
}
