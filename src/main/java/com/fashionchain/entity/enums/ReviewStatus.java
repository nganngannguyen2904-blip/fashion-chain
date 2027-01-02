package com.fashionchain.entity.enums;

public enum ReviewStatus {
    APPROVED("Hiển thị"),
    HIDDEN("Đã ẩn");

    private final String label;
    ReviewStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
