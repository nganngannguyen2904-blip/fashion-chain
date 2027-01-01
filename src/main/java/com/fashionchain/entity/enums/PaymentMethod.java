package com.fashionchain.entity.enums;

public enum PaymentMethod {
    COD("Thanh toán khi nhận hàng (COD)"),
    VNPAY("Thanh toán trước bằng mã QR");

    private final String label;
    PaymentMethod(String label) { this.label = label; }
    public String getLabel() { return label; }
}
