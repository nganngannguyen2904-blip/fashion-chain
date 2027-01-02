package com.fashionchain.entity.enums;

public enum ReferralStatus {
    PENDING("Chờ đơn hàng đủ điều kiện"),
    REWARDED("Đã cộng thưởng"),
    REVOKED("Đã thu hồi");

    private final String label;

    ReferralStatus(String label) { this.label = label; }

    public String getLabel() { return label; }
}
