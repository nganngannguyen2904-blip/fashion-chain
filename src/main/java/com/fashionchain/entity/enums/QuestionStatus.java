package com.fashionchain.entity.enums;

public enum QuestionStatus {
    PENDING("Chờ trả lời", "fc-badge-warning"),
    ANSWERED("Đã trả lời", "fc-badge-success"),
    HIDDEN("Đã ẩn", "fc-badge-muted"),
    REJECTED("Từ chối", "fc-badge-danger");

    private final String label;
    private final String badge;

    QuestionStatus(String label, String badge) {
        this.label = label;
        this.badge = badge;
    }

    public String getLabel() { return label; }
    public String getBadge() { return badge; }
}
