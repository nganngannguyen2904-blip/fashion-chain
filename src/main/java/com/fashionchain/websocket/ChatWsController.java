package com.fashionchain.websocket;

import com.fashionchain.dto.ChatMessageView;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.ChatService;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/** Client gửi /app/chat.send; tin được phát tới hội thoại /topic/chat.{customerId} và hộp thư nhân viên. */
@Controller
public class ChatWsController {

    private final ChatService chatService;
    private final SimpMessagingTemplate messaging;

    public ChatWsController(ChatService chatService, SimpMessagingTemplate messaging) {
        this.chatService = chatService;
        this.messaging = messaging;
    }

    @MessageMapping("/chat.send")
    public void send(ChatMessageView.Payload payload, Principal principal) {
        ChatMessageView msg = chatService.send(AppUserDetails.from(principal), payload.customerId(), payload.content());
        messaging.convertAndSend("/topic/chat." + msg.customerId(), msg);
        messaging.convertAndSend(StompAccessGuard.STAFF_INBOX, msg);
    }

    /** Lỗi nghiệp vụ (tin rỗng, sai hội thoại) chỉ trả về cho người gửi. */
    @MessageExceptionHandler(BusinessException.class)
    @SendToUser(destinations = "/queue/errors", broadcast = false)
    public String onError(BusinessException e) {
        return e.getMessage();
    }
}
