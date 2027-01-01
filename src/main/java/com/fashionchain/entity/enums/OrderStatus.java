package com.fashionchain.entity.enums;

import java.util.List;

/**
 * Quy trình đơn hàng:
 * PENDING -> CONFIRMED -> (PROCESSING ->) SHIPPING -> (DELIVERED ->) COMPLETED.
 * Cho phép chuyển thẳng CONFIRMED -> SHIPPING và SHIPPING -> COMPLETED để linh hoạt vận hành
 * và tương thích quy trình nhanh; hủy được khi PENDING, CONFIRMED hoặc PROCESSING.
 */
public enum OrderStatus {
    PENDING("Chờ xác nhận", "fc-badge-warning"),
    CONFIRMED("Đã xác nhận", "fc-badge-info"),
    PROCESSING("Đang chuẩn bị", "fc-badge-info"),
    SHIPPING("Đang giao", "fc-badge-primary"),
    DELIVERED("Đã giao hàng", "fc-badge-success"),
    COMPLETED("Hoàn tất", "fc-badge-success"),
    CANCELLED("Đã hủy", "fc-badge-muted");

    private final String label;
    private final String badge;

    OrderStatus(String label, String badge) {
        this.label = label;
        this.badge = badge;
    }

    public String getLabel() {
        return label;
    }

    public String getBadge() {
        return badge;
    }

    /** Bước kế tiếp mặc định, null nếu đã kết thúc. */
    public OrderStatus next() {
        return switch (this) {
            case PENDING -> CONFIRMED;
            case CONFIRMED -> SHIPPING;
            case PROCESSING -> SHIPPING;
            case SHIPPING -> COMPLETED;
            case DELIVERED -> COMPLETED;
            default -> null;
        };
    }

    /** Tất cả các trạng thái hợp lệ có thể chuyển sang (không bao gồm CANCELLED). */
    public List<OrderStatus> nextOptions() {
        return switch (this) {
            case PENDING -> List.of(CONFIRMED);
            case CONFIRMED -> List.of(PROCESSING, SHIPPING);
            case PROCESSING -> List.of(SHIPPING);
            case SHIPPING -> List.of(DELIVERED, COMPLETED);
            case DELIVERED -> List.of(COMPLETED);
            default -> List.of();
        };
    }

    public boolean isCancellable() {
        return this == PENDING || this == CONFIRMED || this == PROCESSING;
    }

    public boolean isTerminal() {
        return this == COMPLETED || this == CANCELLED;
    }

    public boolean canMoveTo(OrderStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return nextOptions().contains(target) || (target == CANCELLED && isCancellable());
    }
}
