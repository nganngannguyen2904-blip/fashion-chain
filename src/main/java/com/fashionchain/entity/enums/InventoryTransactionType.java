package com.fashionchain.entity.enums;

public enum InventoryTransactionType {
    IMPORT("Nhập kho"),
    EXPORT("Xuất kho"),
    SALE("Bán hàng"),
    ORDER_CANCEL("Hoàn kho hủy đơn"),
    RETURN_RESTOCK("Hoàn kho đổi trả"),
    TRANSFER_OUT("Xuất điều chuyển"),
    TRANSFER_IN("Nhận điều chuyển"),
    ADJUSTMENT("Điều chỉnh kiểm kê");

    private final String label;

    InventoryTransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
