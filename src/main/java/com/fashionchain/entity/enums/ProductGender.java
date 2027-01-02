package com.fashionchain.entity.enums;

public enum ProductGender {
    MALE("Nam", "Sơ mi, polo, vest, quần tây, jeans và trang phục nam."),
    FEMALE("Nữ", "Đầm, váy, sơ mi, blazer và trang phục nữ."),
    UNISEX("Unisex", "Thiết kế tối giản dễ mặc cho cả nam và nữ.");

    private final String label;
    private final String description;

    ProductGender(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }
}
