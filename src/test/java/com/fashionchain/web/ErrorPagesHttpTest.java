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

/** Trang lỗi do Spring Boot render qua /error (chỉ có khi chạy server thật, MockMvc không đi qua). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ErrorPagesHttpTest {

    @LocalServerPort int port;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;

    private HttpResponse<String> get(String path, String email) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).header("Accept", "text/html");
        if (email != null) {
            b.header("Cookie", AuthCookies.ACCESS + "=" + jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
        }
        return HttpClient.newHttpClient().send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void unknownPage_friendly404() throws Exception {
        HttpResponse<String> res = get("/khong-co-trang-nay", "customer1@fashion.vn"); // khách vãng lai bị chuyển tới trang đăng nhập
        assertThat(res.statusCode()).isEqualTo(404);
        assertThat(res.body()).contains("Trang bạn tìm không tồn tại").contains("Xem sản phẩm").doesNotContain("Whitelabel");
    }

    @Test
    void wrongRole_friendly403() throws Exception {
        HttpResponse<String> res = get("/admin/branches", "staff.hn@fashion.vn");
        assertThat(res.statusCode()).isEqualTo(403);
        assertThat(res.body()).contains("Bạn không có quyền truy cập trang này").doesNotContain("Whitelabel");
    }

    @Test
    void badParameter_friendlyErrorNotWhitelabel() throws Exception {
        HttpResponse<String> res = get("/products?page=abc", null);
        assertThat(res.statusCode()).isEqualTo(400);
        assertThat(res.body()).contains("NẾP").doesNotContain("Whitelabel");
    }
}
