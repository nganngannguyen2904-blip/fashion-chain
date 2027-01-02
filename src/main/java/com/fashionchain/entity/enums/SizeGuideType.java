package com.fashionchain.entity.enums;

public enum SizeGuideType {
    TOP("Áo (Thun / Sơ mi)"),
    BOTTOM("Quần (Jeans / Kaki)"),
    DRESS("Váy / Đầm"),
    OUTERWEAR("Áo khoác / Blazer"),
    ACCESSORY("Phụ kiện (không có bảng size)");

    private final String label;
    SizeGuideType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
