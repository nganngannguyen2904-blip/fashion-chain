package com.fashionchain.dto;

import com.fashionchain.entity.Notification;

import java.time.format.DateTimeFormatter;
import java.util.List;

public record NotificationView(Long id, String message, String link, boolean read, String time, String type) {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm dd/MM");

    public static NotificationView of(Notification n) {
        return new NotificationView(n.getId(), n.getMessage(), n.getLink(), n.isRead(),
                n.getCreatedAt() == null ? "" : n.getCreatedAt().format(TIME),
                n.getType() == null ? "SYSTEM" : n.getType().name());
    }

    /** Kết quả cho chuông thông báo: số chưa đọc + 20 tin mới nhất. */
    public record Inbox(long unread, List<NotificationView> items) {
    }
}
