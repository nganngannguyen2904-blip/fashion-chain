package com.fashionchain.controller.web;

import com.fashionchain.dto.ChatMessageView;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.ChatService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/** /chat: khách (SecurityConfig: CUSTOMER). /admin/chat: nhân viên, quản lý, admin. */
@Controller
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/chat")
    public String customerChat(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("conversation", chatService.open(me, me.id()));
        return "chat/customer";
    }

    @GetMapping("/admin/chat")
    public String staffChat(@AuthenticationPrincipal AppUserDetails me,
                            @RequestParam(required = false) Long customerId, Model model) {
        List<ChatMessageView> inbox = chatService.inbox();
        Long selected = customerId != null ? customerId : inbox.isEmpty() ? null : inbox.get(0).customerId();
        model.addAttribute("inbox", inbox);
        model.addAttribute("conversation", selected == null ? null : chatService.open(me, selected));
        return "chat/staff";
    }
}
