package com.fashionchain.entity.enums;

public enum PaymentStatus {
    UNPAID("Chưa thanh toán", "fc-badge-muted"),
    PENDING("Đang xử lý", "fc-badge-warning"),
    PAID("Đã thanh toán", "fc-badge-success"),
    FAILED("Thất bại", "fc-badge-danger"),
    REFUNDED("Đã hoàn tiền", "fc-badge-info"),
    CANCELLED("Đã hủy", "fc-badge-muted");

    private final String label;
    private final String badge;

    PaymentStatus(String label, String badge) {
        this.label = label;
        this.badge = badge;
    }

    public String getLabel() { return label; }
    public String getBadge() { return badge; }
}
