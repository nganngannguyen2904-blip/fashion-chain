package com.fashionchain.service;

import com.fashionchain.dto.ChatMessageView;
import com.fashionchain.dto.ChatMessageView.Conversation;
import com.fashionchain.entity.ChatMessage;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.NotificationType;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.ChatMessageRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AppUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Mỗi khách hàng có một hội thoại với cửa hàng (khóa = customerId).
 * Khách chỉ đọc/gửi hội thoại của mình; nhân viên, quản lý, admin trả lời mọi hội thoại.
 */
@Service
public class ChatService {

    static final int MAX_LENGTH = 1000;

    private final ChatMessageRepository chatRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Autowired
    public ChatService(ChatMessageRepository chatRepository, UserRepository userRepository,
                       NotificationService notificationService) {
        this.chatRepository = chatRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    public ChatService(ChatMessageRepository chatRepository, UserRepository userRepository) {
        this(chatRepository, userRepository, null);
    }

    @Transactional
    public ChatMessageView send(AppUserDetails actor, Long customerId, String content) {
        String text = content == null ? "" : content.strip();
        if (text.isEmpty() || text.length() > MAX_LENGTH) {
            throw new BusinessException("Tin nhắn phải từ 1 đến " + MAX_LENGTH + " ký tự");
        }
        User customer = conversationOwner(actor, customerId);
        ChatMessage m = new ChatMessage();
        m.setCustomer(customer);
        m.setSender(userRepository.getReferenceById(actor.id()));
        m.setContent(text);
        chatRepository.saveAndFlush(m);

        // Thông báo tin nhắn mới lưu DB + WebSocket
        if (notificationService != null) {
            if (actor.hasRole(Role.CUSTOMER)) {
                notificationService.notifySupportStaff("Tin nhắn mới từ " + customer.getFullName(),
                        "/admin/chat?customerId=" + customer.getId(), NotificationType.CHAT);
            } else {
                notificationService.notify(customer.getId(), "Nhân viên hỗ trợ đã phản hồi tin nhắn của bạn",
                        "/chat", NotificationType.CHAT);
            }
        }
        return ChatMessageView.of(m);
    }

    @Transactional
    public Conversation open(AppUserDetails actor, Long customerId) {
        User customer = conversationOwner(actor, customerId);
        chatRepository.markReadByReader(customer.getId(), actor.id());
        return new Conversation(customer.getId(), customer.getFullName(),
                chatRepository.findByCustomerIdOrderByCreatedAtAscIdAsc(customer.getId()).stream()
                        .map(ChatMessageView::of).toList());
    }

    @Transactional(readOnly = true)
    public long unreadCount(AppUserDetails actor, Long customerId) {
        User customer = conversationOwner(actor, customerId);
        return chatRepository.countUnreadForReader(customer.getId(), actor.id());
    }

    /** Tin mới nhất của từng hội thoại, mới nhất lên đầu (trang chat của nhân viên). */
    @Transactional(readOnly = true)
    public List<ChatMessageView> inbox() {
        return chatRepository.findLatestPerCustomer().stream().map(ChatMessageView::of).toList();
    }

    private User conversationOwner(AppUserDetails actor, Long customerId) {
        boolean isCustomer = actor.hasRole(Role.CUSTOMER);
        Long id = customerId == null && isCustomer ? actor.id() : customerId;
        if (id == null) {
            throw new BusinessException("Chưa chọn hội thoại");
        }
        if (isCustomer && !id.equals(actor.id())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Không thể xem hội thoại của khách khác");
        }
        return userRepository.findById(id)
                .filter(u -> u.getRole() == Role.CUSTOMER)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy hội thoại"));
    }
}
