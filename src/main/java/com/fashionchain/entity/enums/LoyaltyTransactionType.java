package com.fashionchain.entity.enums;

public enum LoyaltyTransactionType {
    EARN_ORDER("Tích điểm đơn hàng"),
    REVOKE_RETURN("Thu hồi điểm do đổi trả"),
    REFERRAL_BONUS("Thưởng giới thiệu bạn bè"),
    REFERRAL_REVOKE("Thu hồi thưởng giới thiệu"),
    REDEEM("Đổi điểm ưu đãi"),
    ADMIN_ADJUST("Điều chỉnh từ Quản trị");

    private final String label;

    LoyaltyTransactionType(String label) { this.label = label; }

    public String getLabel() { return label; }
}
