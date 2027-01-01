package com.fashionchain.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lưu giỏ hàng khách vãng lai (chưa đăng nhập) trong cookie HttpOnly (STATELESS).
 * Định dạng gọn: "variantId:qty:branchId,variantId:qty:branchId" (tối đa 30 dòng).
 */
public final class GuestCartCookie {

    public static final String NAME = "FC_GUEST_CART";
    private static final int MAX_LINES = 30;

    private GuestCartCookie() {}

    public record GuestLine(Long variantId, int quantity, Long branchId) {}

    public static List<GuestLine> read(HttpServletRequest request) {
        if (request == null || request.getCookies() == null) return List.of();
        for (Cookie c : request.getCookies()) {
            if (NAME.equals(c.getName())) {
                return parse(c.getValue());
            }
        }
        return List.of();
    }

    public static List<GuestLine> parse(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        Map<Long, GuestLine> map = new LinkedHashMap<>();
        for (String part : raw.split(",")) {
            if (map.size() >= MAX_LINES) break;
            String[] tokens = part.trim().split(":");
            if (tokens.length < 2) continue;
            try {
                Long vid = Long.valueOf(tokens[0]);
                int qty = Integer.parseInt(tokens[1]);
                Long bid = (tokens.length >= 3 && !tokens[2].isBlank() && !"0".equals(tokens[2]))
                        ? Long.valueOf(tokens[2]) : null;
                if (vid > 0 && qty > 0 && qty <= 99) {
                    map.put(vid, new GuestLine(vid, qty, bid));
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return new ArrayList<>(map.values());
    }

    public static String serialize(List<GuestLine> lines) {
        if (lines == null || lines.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (GuestLine l : lines) {
            if (count >= MAX_LINES) break;
            if (l.variantId() == null || l.quantity() <= 0) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(l.variantId()).append(':').append(Math.min(99, l.quantity()))
                    .append(':').append(l.branchId() != null ? l.branchId() : 0);
            count++;
        }
        return sb.toString();
    }

    public static void write(HttpServletResponse response, List<GuestLine> lines) {
        String value = serialize(lines);
        ResponseCookie cookie = ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(value.isEmpty() ? Duration.ZERO : Duration.ofDays(7))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public static void clear(HttpServletResponse response) {
        write(response, List.of());
    }
}
