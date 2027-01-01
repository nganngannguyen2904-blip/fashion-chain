package com.fashionchain.controller.api;

import com.fashionchain.dto.ChatMessageView;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.ChatService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lịch sử hội thoại của chính khách, cho khung chat nổi (SecurityConfig: CUSTOMER). */
@RestController
public class ChatApiController {

    private final ChatService chatService;

    public ChatApiController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/api/chat")
    public ChatMessageView.Conversation conversation(@AuthenticationPrincipal AppUserDetails me) {
        return chatService.open(me, me.id());
    }
}
