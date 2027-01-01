package com.fashionchain.entity.enums;

public enum NotificationType {
    SYSTEM("Hệ thống"),
    ORDER("Đơn hàng"),
    LOW_STOCK("Cảnh báo tồn kho"),
    CHAT("Tin nhắn"),
    VOUCHER("Mã giảm giá"),
    RESTOCK("Có hàng trở lại"),
    TRANSFER("Điều chuyển kho"),
    RETURN("Đổi trả hàng");

    private final String label;
    NotificationType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
