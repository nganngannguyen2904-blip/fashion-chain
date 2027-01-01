package com.fashionchain.entity.enums;

public enum DeliveryMethod {
    STANDARD("Giao hàng tiêu chuẩn"),
    EXPRESS("Giao hàng nhanh"),
    PICKUP("Nhận tại cửa hàng");

    private final String label;
    DeliveryMethod(String label) { this.label = label; }
    public String getLabel() { return label; }
}
