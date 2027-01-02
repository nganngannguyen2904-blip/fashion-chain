package com.fashionchain.websocket;

import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** STOMP thật qua WebSocket (cổng ngẫu nhiên), xác thực bằng cookie ACCESS_TOKEN như trình duyệt. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WebSocketIntegrationTest {

    static final String MARK = "ws-test ";

    @LocalServerPort int port;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;
    @Autowired JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from chat_messages where content like ?", MARK + "%");
    }

    /** Lưu frame cuối nhận được (MESSAGE hoặc ERROR) dưới dạng chuỗi. */
    static class Inbox extends StompSessionHandlerAdapter {
        final BlockingQueue<String> frames = new LinkedBlockingQueue<>();

        @Override public Type getPayloadType(StompHeaders headers) { return byte[].class; }
        @Override public void handleFrame(StompHeaders headers, Object payload) {
            frames.add(new String((byte[]) payload, StandardCharsets.UTF_8));
        }
        @Override public void handleTransportError(StompSession session, Throwable ex) { frames.add("TRANSPORT:" + ex); }
    }

    private StompSession connect(String email, Inbox handler) throws Exception {
        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        if (email != null) {
            String token = jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow());
            headers.add("Cookie", AuthCookies.ACCESS + "=" + token);
        }
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        return client.connectAsync("ws://localhost:" + port + "/ws/websocket", headers, new StompHeaders(), handler)
                .get(5, TimeUnit.SECONDS);
    }

    private static void send(StompSession s, String destination, String json) {
        StompHeaders h = new StompHeaders();
        h.setDestination(destination);
        h.setContentType(MimeTypeUtils.APPLICATION_JSON);
        s.send(h, json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void staffReply_reachesCustomerConversation() throws Exception {
        Inbox customerInbox = new Inbox();
        StompSession customer = connect("customer1@fashion.vn", customerInbox);
        customer.subscribe("/topic/chat.7", customerInbox);
        StompSession staff = connect("staff.hn@fashion.vn", new Inbox());
        Thread.sleep(300); // chờ broker ghi nhận subscription

        send(staff, "/app/chat.send", "{\"customerId\":7,\"content\":\"" + MARK + "chào bạn\"}");
        String frame = customerInbox.frames.poll(5, TimeUnit.SECONDS);
        assertThat(frame).contains(MARK + "chào bạn").contains("\"fromStaff\":true").contains("\"customerId\":7");
        customer.disconnect();
        staff.disconnect();
    }

    @Test
    void customer_cannotSubscribeOrPostIntoOthersConversation() throws Exception {
        Inbox spy = new Inbox();
        StompSession s = connect("customer1@fashion.vn", spy);
        s.subscribe("/topic/chat.8", spy);
        assertThat(spy.frames.poll(5, TimeUnit.SECONDS)).isNotNull(); // ERROR frame / kết nối bị đóng

        Inbox errors = new Inbox();
        StompSession s2 = connect("customer1@fashion.vn", errors);
        s2.subscribe("/user/queue/errors", errors);
        Thread.sleep(300);
        send(s2, "/app/chat.send", "{\"customerId\":8,\"content\":\"" + MARK + "spam\"}");
        assertThat(errors.frames.poll(5, TimeUnit.SECONDS)).contains("hội thoại của khách khác");
        assertThat(jdbc.queryForObject("select count(*) from chat_messages where content like ?", Integer.class, MARK + "%")).isZero();
        s2.disconnect();
    }

    @Test
    void customerMessage_reachesAdminAndStaffInboxRealtime() throws Exception {
        Inbox adminInbox = new Inbox();
        Inbox staffInbox = new Inbox();
        Inbox adminConv = new Inbox();
        StompSession admin = connect("admin@fashion.vn", adminInbox);
        admin.subscribe("/topic/chat.staff", adminInbox);
        admin.subscribe("/topic/chat.7", adminConv);
        StompSession staff = connect("staff.hn@fashion.vn", staffInbox);
        staff.subscribe("/topic/chat.staff", staffInbox);
        StompSession customer = connect("customer1@fashion.vn", new Inbox());
        Thread.sleep(300);

        send(customer, "/app/chat.send", "{\"customerId\":7,\"content\":\"" + MARK + "shop ơi\"}");
        assertThat(adminInbox.frames.poll(5, TimeUnit.SECONDS)).contains(MARK + "shop ơi").contains("\"fromStaff\":false");
        assertThat(staffInbox.frames.poll(5, TimeUnit.SECONDS)).contains(MARK + "shop ơi").contains("\"fromStaff\":false");
        assertThat(adminConv.frames.poll(5, TimeUnit.SECONDS)).contains(MARK + "shop ơi").contains("\"fromStaff\":false");
        customer.disconnect();
        admin.disconnect();
        staff.disconnect();
    }

    @Test
    void anonymousHandshake_rejected() {
        assertThatThrownBy(() -> connect(null, new Inbox())).isInstanceOf(ExecutionException.class);
    }
}
