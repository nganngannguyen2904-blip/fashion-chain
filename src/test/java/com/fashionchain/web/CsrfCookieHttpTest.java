package com.fashionchain.web;

import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Hồi quy: request đã đăng nhập không được xoay CSRF token, nếu không fetch() chạy nền (chuông thông báo)
 * làm token trên trang đang mở mất hiệu lực. Chạy HTTP thật vì MockMvc csrf() thay repository CSRF trong context test.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CsrfCookieHttpTest {

    @LocalServerPort int port;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;

    @Test
    void authenticatedRequests_keepCsrfCookie() throws Exception {
        // customer2: thông báo mẫu duy nhất đã đọc, nên read-all không đổi dữ liệu
        String cookies = AuthCookies.ACCESS + "=" + jwtService.generateAccessToken(userRepository.findByEmail("customer2@fashion.vn").orElseThrow())
                + "; XSRF-TOKEN=fixed-token-123";
        HttpClient http = HttpClient.newHttpClient();
        for (String path : new String[]{"/api/notifications", "/chat", "/orders"}) {
            HttpResponse<String> res = http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .header("Cookie", cookies).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(res.statusCode()).as(path).isEqualTo(200);
            assertThat(res.headers().allValues("Set-Cookie")).as(path).noneMatch(c -> c.startsWith("XSRF-TOKEN"));
        }
        HttpResponse<String> post = http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/notifications/read-all"))
                .header("Cookie", cookies).header("X-XSRF-TOKEN", "fixed-token-123")
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(post.statusCode()).isEqualTo(204);
    }
}
