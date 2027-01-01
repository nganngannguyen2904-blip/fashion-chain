package com.fashionchain.security;

import com.fashionchain.dto.AuthTokens;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import java.time.Duration;

/** Ghi/đọc/xóa cookie JWT cho giao diện Thymeleaf. HttpOnly nên JavaScript không đọc được token. */
@Component
public class AuthCookies {

    public static final String ACCESS = "ACCESS_TOKEN";
    public static final String REFRESH = "REFRESH_TOKEN";

    private final boolean secure;
    private final Duration accessTtl;
    private final Duration refreshTtl;

    public AuthCookies(@Value("${app.cookie.secure}") boolean secure,
                       @Value("${app.jwt.access-ttl}") Duration accessTtl,
                       @Value("${app.jwt.refresh-ttl}") Duration refreshTtl) {
        this.secure = secure;
        this.accessTtl = accessTtl;
        this.refreshTtl = refreshTtl;
    }

    public void write(HttpServletResponse response, AuthTokens tokens) {
        add(response, ACCESS, tokens.accessToken(), accessTtl);
        add(response, REFRESH, tokens.refreshToken(), refreshTtl);
    }

    public void clear(HttpServletResponse response) {
        add(response, ACCESS, "", Duration.ZERO);
        add(response, REFRESH, "", Duration.ZERO);
    }

    public static String read(HttpServletRequest request, String name) {
        Cookie c = WebUtils.getCookie(request, name);
        return c == null || c.getValue().isBlank() ? null : c.getValue();
    }

    private void add(HttpServletResponse response, String name, String value, Duration maxAge) {
        // Path "/" để filter tự làm mới access token ở mọi trang.
        ResponseCookie cookie = ResponseCookie.from(name, value)
                .httpOnly(true).secure(secure).sameSite("Lax").path("/").maxAge(maxAge).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
