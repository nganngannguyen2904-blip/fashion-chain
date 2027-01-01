package com.fashionchain.websocket;

import com.fashionchain.entity.enums.Role;
import com.fashionchain.security.AppUserDetails;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StompAccessGuardTest {

    static final AppUserDetails CUSTOMER = new AppUserDetails(7L, "c@x", "C", Role.CUSTOMER, null);
    static final AppUserDetails STAFF = new AppUserDetails(5L, "s@x", "S", Role.STAFF, 1L);

    @Test
    void customer_onlyOwnConversationAndPersonalQueues() {
        assertThat(StompAccessGuard.canSubscribe(CUSTOMER, "/user/queue/notifications")).isTrue();
        assertThat(StompAccessGuard.canSubscribe(CUSTOMER, "/topic/chat.7")).isTrue();
        assertThat(StompAccessGuard.canSubscribe(CUSTOMER, "/topic/chat.8")).isFalse();
        assertThat(StompAccessGuard.canSubscribe(CUSTOMER, "/topic/chat.7x")).isFalse();
        assertThat(StompAccessGuard.canSubscribe(CUSTOMER, "/topic/chat.staff")).isFalse();
        assertThat(StompAccessGuard.canSubscribe(CUSTOMER, "/topic/anything")).isFalse();
    }

    @Test
    void staff_anyConversationAndInbox() {
        assertThat(StompAccessGuard.canSubscribe(STAFF, "/topic/chat.8")).isTrue();
        assertThat(StompAccessGuard.canSubscribe(STAFF, "/topic/chat.staff")).isTrue();
        assertThat(StompAccessGuard.canSubscribe(STAFF, "/topic/other")).isFalse();
    }
}
