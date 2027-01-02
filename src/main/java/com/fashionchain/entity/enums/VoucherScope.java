package com.fashionchain.entity.enums;

public enum VoucherScope {
    ALL("Toàn hệ thống"),
    CATEGORY("Theo danh mục"),
    PRODUCT("Theo sản phẩm"),
    BRANCH("Theo chi nhánh");

    private final String label;
    VoucherScope(String label) { this.label = label; }
    public String getLabel() { return label; }
}
