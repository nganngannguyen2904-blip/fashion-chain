package com.fashionchain.websocket;

import com.fashionchain.entity.enums.Role;
import com.fashionchain.security.AppUserDetails;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

/**
 * Phân quyền từng frame STOMP từ client:
 * - SEND chỉ vào /app/** (không cho client tự đẩy tin thẳng lên /topic để giả mạo).
 * - SUBSCRIBE: /user/queue/** của chính mình; /topic/chat.{id} nếu là chủ hội thoại hoặc nhân viên;
 *   /topic/chat.staff chỉ nhân viên. Mọi đích khác bị từ chối.
 */
@Component
public class StompAccessGuard implements ChannelInterceptor {

    static final String STAFF_INBOX = "/topic/chat.staff";

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor acc = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (acc == null || acc.getCommand() == null) {
            return message;
        }
        StompCommand command = acc.getCommand();
        if (command == StompCommand.SEND || command == StompCommand.SUBSCRIBE) {
            AppUserDetails user = AppUserDetails.from(acc.getUser());
            String dest = acc.getDestination();
            boolean allowed = user != null && dest != null
                    && (command == StompCommand.SEND ? dest.startsWith("/app/") : canSubscribe(user, dest));
            if (!allowed) {
                throw new MessageDeliveryException("Không có quyền với " + dest);
            }
        }
        return message;
    }

    static boolean canSubscribe(AppUserDetails user, String dest) {
        boolean staff = !user.hasRole(Role.CUSTOMER);
        if (dest.startsWith("/user/queue/")) {
            return true;
        }
        if (dest.equals(STAFF_INBOX)) {
            return staff;
        }
        if (dest.startsWith("/topic/chat.")) {
            String id = dest.substring("/topic/chat.".length());
            return id.matches("\\d+") && (staff || id.equals(String.valueOf(user.id())));
        }
        return false;
    }
}
