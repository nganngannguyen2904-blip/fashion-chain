package com.fashionchain.entity.enums;

public enum StylistAppointmentStatus {
    PENDING("Chờ xác nhận", "fc-badge-warning"),
    CONFIRMED("Đã xác nhận", "fc-badge-info"),
    COMPLETED("Đã hoàn thành", "fc-badge-success"),
    CANCELLED("Đã hủy", "fc-badge-muted"),
    NO_SHOW("Khách không đến", "fc-badge-danger");

    private final String label;
    private final String badge;

    StylistAppointmentStatus(String label, String badge) {
        this.label = label;
        this.badge = badge;
    }

    public String getLabel() { return label; }
    public String getBadge() { return badge; }
}
