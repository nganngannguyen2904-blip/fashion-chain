package com.fashionchain.entity.enums;

public enum ReturnStatus {
    PENDING("Chờ tiếp nhận", "fc-badge-warning"),
    APPROVED("Đã chấp nhận", "fc-badge-info"),
    REJECTED("Đã từ chối", "fc-badge-danger"),
    RECEIVED("Đã nhận hàng hoàn", "fc-badge-primary"),
    RESTOCKED("Đã nhập lại kho", "fc-badge-info"),
    REFUNDED("Đã hoàn tiền", "fc-badge-success");

    private final String label;
    private final String badge;

    ReturnStatus(String label, String badge) {
        this.label = label;
        this.badge = badge;
    }

    public String getLabel() { return label; }
    public String getBadge() { return badge; }
}
