package com.fashionchain.security;

import com.fashionchain.dto.AuthTokens;
import com.fashionchain.dto.LoginRequest;
import com.fashionchain.exception.InvalidTokenException;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.service.AuthService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Chạy trên MySQL với dữ liệu mẫu (data.sql), mỗi test rollback. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired AuthService authService;
    @Autowired UserRepository userRepository;

    private Cookie accessCookie(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
    }

    @Test
    void anonymous_publicHome_ok() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
    }

    @Test
    void anonymous_adminPage_redirectsToLogin() throws Exception {
        mvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/auth/login"));
    }

    @Test
    void anonymous_api_401() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void customer_cannotAccessAdmin_403() throws Exception {
        mvc.perform(get("/admin").cookie(accessCookie("customer1@fashion.vn"))).andExpect(status().isForbidden());
    }

    @Test
    void staff_canAccessAdmin() throws Exception {
        mvc.perform(get("/admin").cookie(accessCookie("staff.hn@fashion.vn"))).andExpect(status().isOk());
    }

    @Test
    void staff_cannotAccessAdminOnlyPages_403() throws Exception {
        mvc.perform(get("/admin/branches").cookie(accessCookie("staff.hn@fashion.vn"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/users").cookie(accessCookie("manager.hn@fashion.vn"))).andExpect(status().isForbidden());
    }

    @Test
    void bearerHeader_authenticatesApi() throws Exception {
        String token = jwtService.generateAccessToken(userRepository.findByEmail("manager.dn@fashion.vn").orElseThrow());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("manager.dn@fashion.vn"))
                .andExpect(jsonPath("$.role").value("BRANCH_MANAGER"))
                .andExpect(jsonPath("$.branchId").value(2));
    }

    @Test
    void invalidBearer_401() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer garbage")).andExpect(status().isUnauthorized());
    }

    @Test
    void webLogin_seedAccount_setsCookiesAndRedirectsByRole() throws Exception {
        MvcResult r = mvc.perform(post("/auth/login").with(csrf())
                        .param("email", "customer1@fashion.vn").param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andReturn();
        assertThat(r.getResponse().getHeaders("Set-Cookie"))
                .anyMatch(c -> c.startsWith("ACCESS_TOKEN=") && c.contains("HttpOnly"))
                .anyMatch(c -> c.startsWith("REFRESH_TOKEN=") && c.contains("HttpOnly"));

        mvc.perform(post("/auth/login").with(csrf())
                        .param("email", "admin@fashion.vn").param("password", "123456"))
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    void webLogin_wrongPassword_showsError() throws Exception {
        mvc.perform(post("/auth/login").with(csrf())
                        .param("email", "customer1@fashion.vn").param("password", "wrong"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Email hoặc mật khẩu không đúng")));
    }

    @Test
    void webLogin_withoutCsrf_403() throws Exception {
        mvc.perform(post("/auth/login").param("email", "customer1@fashion.vn").param("password", "123456"))
                .andExpect(status().isForbidden());
    }

    @Test
    void webRegister_thenLogin() throws Exception {
        mvc.perform(post("/auth/register").with(csrf())
                        .param("fullName", "Khách Test").param("email", "newbie@fashion.vn")
                        .param("phone", "0911222333").param("password", "secret1"))
                .andExpect(redirectedUrl("/auth/login?registered"));
        mvc.perform(post("/auth/login").with(csrf())
                        .param("email", "newbie@fashion.vn").param("password", "secret1"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void webRegister_invalidInput_showsErrors() throws Exception {
        mvc.perform(post("/auth/register").with(csrf())
                        .param("fullName", "").param("email", "not-an-email").param("password", "123"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Email không hợp lệ")));
    }

    @Test
    void expiredAccess_withRefreshCookie_autoRefreshes() throws Exception {
        AuthTokens tokens = authService.login(new LoginRequest("customer2@fashion.vn", "123456"));
        MvcResult r = mvc.perform(get("/api/auth/me")
                        .cookie(new Cookie(AuthCookies.ACCESS, "expired-or-garbage"))
                        .cookie(new Cookie(AuthCookies.REFRESH, tokens.refreshToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("customer2@fashion.vn"))
                .andReturn();
        assertThat(r.getResponse().getHeaders("Set-Cookie")).anyMatch(c -> c.startsWith("ACCESS_TOKEN=ey"));
        // token cũ đã bị rotate
        assertThatThrownBy(() -> authService.refresh(tokens.refreshToken())).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void logout_revokesRefreshAndClearsCookies() throws Exception {
        AuthTokens tokens = authService.login(new LoginRequest("customer1@fashion.vn", "123456"));
        MvcResult r = mvc.perform(post("/auth/logout").with(csrf())
                        .cookie(new Cookie(AuthCookies.REFRESH, tokens.refreshToken())))
                .andExpect(redirectedUrl("/"))
                .andReturn();
        assertThat(r.getResponse().getHeaders("Set-Cookie")).anyMatch(c -> c.startsWith("REFRESH_TOKEN=;") && c.contains("Max-Age=0"));
        assertThatThrownBy(() -> authService.refresh(tokens.refreshToken())).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void apiLogin_refresh_logout_flow() throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"staff.hcm@fashion.vn\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn().getResponse().getContentAsString();
        String refresh = com.jayway.jsonpath.JsonPath.read(body, "$.refreshToken");

        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isOk());
        // dùng lại token đã rotate -> 401
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void apiLogin_wrongPassword_401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"staff.hcm@fashion.vn\",\"password\":\"bad\"}"))
                .andExpect(status().isUnauthorized());
    }
}
