package com.fashionchain.service;

import com.fashionchain.dto.NotificationView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Không @Transactional: tin WebSocket chỉ gửi SAU khi commit, nên test phải commit thật rồi tự dọn. */
@SpringBootTest
class NotificationServiceTest {

    static final String MARK = "ntest-";

    @Autowired NotificationService notificationService;
    @Autowired TransactionTemplate tx;
    @Autowired JdbcTemplate jdbc;
    @MockBean SimpMessagingTemplate messaging;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from notifications where message like ?", MARK + "%");
    }

    private int rows(String message) {
        return jdbc.queryForObject("select count(*) from notifications where message = ?", Integer.class, message);
    }

    @Test
    void notify_savesAndSends() {
        notificationService.notify(7L, MARK + "a", "/orders/1");
        assertThat(rows(MARK + "a")).isEqualTo(1);
        verify(messaging).convertAndSendToUser(eq("customer1@fashion.vn"), eq("/queue/notifications"),
                argThat((NotificationView v) -> v.message().equals(MARK + "a") && v.link().equals("/orders/1") && !v.read()));
    }

    @Test
    void notify_rolledBack_notSent() {
        tx.executeWithoutResult(status -> {
            notificationService.notify(7L, MARK + "b", null);
            status.setRollbackOnly();
        });
        assertThat(rows(MARK + "b")).isZero();
        verifyNoInteractions(messaging);
    }

    @Test
    void notifyBranchStaff_reachesStaffAndManagerOfThatBranchOnly() {
        notificationService.notifyBranchStaff(3L, MARK + "c", "/admin/orders/9");
        verify(messaging).convertAndSendToUser(eq("manager.hcm@fashion.vn"), anyString(), any(Object.class));
        verify(messaging).convertAndSendToUser(eq("staff.hcm@fashion.vn"), anyString(), any(Object.class));
        verify(messaging).convertAndSendToUser(eq("admin@fashion.vn"), anyString(), any(Object.class));
        verifyNoMoreInteractions(messaging);
        assertThat(rows(MARK + "c")).isEqualTo(3);
    }

    @Test
    void inbox_andMarkAllRead() {
        notificationService.notify(8L, MARK + "d", null);
        NotificationView.Inbox inbox = notificationService.inbox(8L);
        assertThat(inbox.items().get(0).message()).isEqualTo(MARK + "d");
        assertThat(inbox.unread()).isPositive();
        notificationService.markAllRead(8L);
        assertThat(notificationService.inbox(8L).unread()).isZero();
        jdbc.update("update notifications set is_read = 1 where user_id = 8"); // seed: thông báo của user 8 vốn đã đọc
    }
}
