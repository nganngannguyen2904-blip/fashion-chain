package com.fashionchain.controller.api;

import com.fashionchain.dto.NotificationView;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Chuông thông báo trên navbar: mọi người dùng đã đăng nhập. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationApiController {

    private final NotificationService notificationService;

    public NotificationApiController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public NotificationView.Inbox inbox(@AuthenticationPrincipal AppUserDetails me) {
        return notificationService.inbox(me.id());
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> readAll(@AuthenticationPrincipal AppUserDetails me) {
        notificationService.markAllRead(me.id());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<Void> readOne(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id) {
        notificationService.markOneRead(me.id(), id);
        return ResponseEntity.noContent().build();
    }
}
