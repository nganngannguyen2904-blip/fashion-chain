package com.fashionchain.entity.enums;

import java.util.List;

/** Quy trình phiếu điều chuyển giữa các chi nhánh: DRAFT -> PENDING -> APPROVED -> IN_TRANSIT -> RECEIVED. */
public enum TransferStatus {
    DRAFT("Bản nháp", "fc-badge-muted"),
    PENDING("Chờ duyệt", "fc-badge-warning"),
    APPROVED("Đã duyệt", "fc-badge-info"),
    IN_TRANSIT("Đang vận chuyển", "fc-badge-primary"),
    RECEIVED("Đã nhận hàng", "fc-badge-success"),
    REJECTED("Từ chối", "fc-badge-danger"),
    CANCELLED("Đã hủy", "fc-badge-muted");

    private final String label;
    private final String badge;

    TransferStatus(String label, String badge) {
        this.label = label;
        this.badge = badge;
    }

    public String getLabel() {
        return label;
    }

    public String getBadge() {
        return badge;
    }

    public List<TransferStatus> allowedNext() {
        return switch (this) {
            case DRAFT -> List.of(PENDING, CANCELLED);
            case PENDING -> List.of(APPROVED, REJECTED, CANCELLED);
            case APPROVED -> List.of(IN_TRANSIT, CANCELLED);
            case IN_TRANSIT -> List.of(RECEIVED);
            default -> List.of();
        };
    }

    public boolean canMoveTo(TransferStatus target) {
        return target != null && allowedNext().contains(target);
    }
}
