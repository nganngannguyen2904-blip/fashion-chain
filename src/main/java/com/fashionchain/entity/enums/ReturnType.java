package com.fashionchain.entity.enums;

public enum ReturnType {
    RETURN("Trả hàng hoàn tiền"),
    EXCHANGE("Đổi sản phẩm");

    private final String label;
    ReturnType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
