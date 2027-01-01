package com.fashionchain.entity.enums;

public enum CampaignType {
    HERO_VIDEO("Hero Video Trang chủ"),
    SEASONAL("Chiến dịch theo mùa"),
    PROMO("Banner ưu đãi");

    private final String label;

    CampaignType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
