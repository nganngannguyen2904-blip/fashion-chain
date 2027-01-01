package com.fashionchain.dto;

import com.fashionchain.entity.ChatMessage;
import com.fashionchain.entity.enums.Role;

import java.time.format.DateTimeFormatter;
import java.util.List;

/** fromStaff: tin do phía cửa hàng gửi (nhân viên/quản lý/admin). */
public record ChatMessageView(Long id, Long customerId, String customerName, Long senderId, String senderName,
                              boolean fromStaff, String content, String time) {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm dd/MM");

    public static ChatMessageView of(ChatMessage m) {
        return new ChatMessageView(m.getId(), m.getCustomer().getId(), m.getCustomer().getFullName(),
                m.getSender().getId(), m.getSender().getFullName(), m.getSender().getRole() != Role.CUSTOMER,
                m.getContent(), m.getCreatedAt() == null ? "" : m.getCreatedAt().format(TIME));
    }

    /** Một hội thoại: khách + toàn bộ tin nhắn. */
    public record Conversation(Long customerId, String customerName, List<ChatMessageView> messages) {
    }

    /** Payload client gửi lên /app/chat.send; khách có thể bỏ trống customerId. */
    public record Payload(Long customerId, String content) {
    }
}
