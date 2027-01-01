package com.fashionchain.web;

import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RealtimePagesTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;
    @Autowired JdbcTemplate jdbc;

    private Cookie as(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
    }

    @Test
    void customerChat_showsOwnHistory_escaped() throws Exception {
        jdbc.update("insert into chat_messages (customer_id, sender_id, content) values (7, 7, '<script>alert(1)</script>')");
        mvc.perform(get("/chat").cookie(as("customer1@fashion.vn"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("còn hàng ở Hà Nội không")))
                .andExpect(content().string(containsString("&lt;script&gt;alert(1)&lt;/script&gt;")))
                .andExpect(content().string(not(containsString("<script>alert(1)"))))
                .andExpect(content().string(not(containsString("đổi size đơn hàng")))) // tin của customer2
                .andExpect(content().string(containsString("data-customer-id=\"7\"")));
    }

    @Test
    void staffChat_listsConversations() throws Exception {
        mvc.perform(get("/admin/chat").cookie(as("staff.hn@fashion.vn"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Hoàng Gia Huy")))
                .andExpect(content().string(containsString("data-mine=\"staff\"")));
        mvc.perform(get("/admin/chat").param("customerId", "7").cookie(as("staff.hn@fashion.vn")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("còn hàng ở Hà Nội không")));
    }

    @Test
    void chatPages_roleSeparation() throws Exception {
        mvc.perform(get("/chat").cookie(as("staff.hn@fashion.vn"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/chat").cookie(as("customer1@fashion.vn"))).andExpect(status().isForbidden());
    }

    @Test
    void notificationsApi() throws Exception {
        Cookie c = as("customer1@fashion.vn");
        mvc.perform(get("/api/notifications").cookie(c)).andExpect(status().isOk())
                .andExpect(jsonPath("$.unread").value(1))
                .andExpect(jsonPath("$.items[0].message").value(containsString("đang được giao")));
        mvc.perform(post("/api/notifications/read-all").cookie(c)).andExpect(status().isForbidden()); // thiếu CSRF
        mvc.perform(post("/api/notifications/read-all").cookie(c).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/notifications").cookie(c)).andExpect(jsonPath("$.unread").value(0));
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }

    @Test
    void bellAndScripts_onlyForLoggedIn() throws Exception {
        mvc.perform(get("/")).andExpect(content().string(not(containsString("notifBadge"))))
                .andExpect(content().string(not(containsString("ws-client.js"))));
        mvc.perform(get("/").cookie(as("customer1@fashion.vn")))
                .andExpect(content().string(containsString("notifBadge")))
                .andExpect(content().string(containsString("ws-client.js")));
    }
}
