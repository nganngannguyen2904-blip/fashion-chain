package com.fashionchain.entity.enums;

public enum LoyaltyTier {
    MEMBER("Member", 0, "Tích 1 điểm / 10.000 ₫ · Quyền truy cập Lookbook & Outfit Studio"),
    SILVER("Silver", 200, "Ưu tiên đặt lịch Stylist · Quà sinh nhật thành viên"),
    GOLD("Gold", 600, "Miễn phí gói quà · Ưu đãi độc quyền bộ sưu tập theo mùa"),
    ELITE("Elite", 1500, "Đặc quyền VIP Stylist 1-1 · Early Access mở bán & quà tặng đặc biệt");

    private final String label;
    private final int minLifetimePoints;
    private final String perks;

    LoyaltyTier(String label, int minLifetimePoints, String perks) {
        this.label = label;
        this.minLifetimePoints = minLifetimePoints;
        this.perks = perks;
    }

    public String getLabel() { return label; }
    public int getMinLifetimePoints() { return minLifetimePoints; }
    public String getPerks() { return perks; }

    public static LoyaltyTier resolve(int lifetimePoints) {
        if (lifetimePoints >= ELITE.minLifetimePoints) return ELITE;
        if (lifetimePoints >= GOLD.minLifetimePoints) return GOLD;
        if (lifetimePoints >= SILVER.minLifetimePoints) return SILVER;
        return MEMBER;
    }
}
