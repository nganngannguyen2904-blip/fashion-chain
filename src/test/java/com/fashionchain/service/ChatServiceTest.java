package com.fashionchain.service;

import com.fashionchain.dto.ChatMessageView;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Dữ liệu mẫu: customer1 (7) có 2 tin, customer2 (8) có 1 tin. */
@SpringBootTest
@Transactional
class ChatServiceTest {

    static final AppUserDetails CUSTOMER1 = new AppUserDetails(7L, "customer1@fashion.vn", "Khách 1", Role.CUSTOMER, null);
    static final AppUserDetails STAFF_HN = new AppUserDetails(5L, "staff.hn@fashion.vn", "Staff", Role.STAFF, 1L);

    @Autowired ChatService chatService;

    private static HttpStatus status(Throwable e) {
        return ((BusinessException) e).getStatus();
    }

    @Test
    void customer_sendToOtherConversation_forbidden() {
        assertThatThrownBy(() -> chatService.send(CUSTOMER1, 8L, "xin chào"))
                .isInstanceOf(BusinessException.class).extracting(ChatServiceTest::status).isEqualTo(HttpStatus.FORBIDDEN);
        assertThatThrownBy(() -> chatService.open(CUSTOMER1, 8L))
                .extracting(ChatServiceTest::status).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void emptyContent_rejected() {
        assertThatThrownBy(() -> chatService.send(CUSTOMER1, null, "   ")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> chatService.send(CUSTOMER1, null, null)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> chatService.send(CUSTOMER1, null, "a".repeat(1001))).isInstanceOf(BusinessException.class);
    }

    @Test
    void customer_sendsToOwnConversation_trimmed() {
        ChatMessageView v = chatService.send(CUSTOMER1, null, "  còn size L không?  ");
        assertThat(v.customerId()).isEqualTo(7L);
        assertThat(v.content()).isEqualTo("còn size L không?");
        assertThat(v.fromStaff()).isFalse();
        assertThat(chatService.open(CUSTOMER1, 7L).messages()).hasSize(3).last().isEqualTo(v);
    }

    @Test
    void staff_repliesAnyCustomer_andSeesInbox() {
        ChatMessageView v = chatService.send(STAFF_HN, 8L, "<b>Được bạn nhé</b>");
        assertThat(v.fromStaff()).isTrue();
        assertThat(v.content()).isEqualTo("<b>Được bạn nhé</b>"); // lưu nguyên văn, giao diện escape khi hiển thị
        assertThat(chatService.inbox()).extracting(ChatMessageView::customerId).first().isEqualTo(8L);
        assertThat(chatService.open(STAFF_HN, 8L).customerName()).isEqualTo("Hoàng Gia Huy");
    }

    @Test
    void conversation_mustBelongToCustomer() {
        assertThatThrownBy(() -> chatService.send(STAFF_HN, 5L, "hi"))
                .extracting(ChatServiceTest::status).isEqualTo(HttpStatus.NOT_FOUND);
        assertThatThrownBy(() -> chatService.send(STAFF_HN, null, "hi")).isInstanceOf(BusinessException.class);
    }
}
