package com.fashionchain.web;

import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Trang chủ và lượt "đi qua mọi trang" với cả 4 role trên dữ liệu mẫu. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UiPagesTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;

    private Cookie as(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
    }

    @Test
    void home_showsCategoriesNewestProductsAndBranches() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Áo Blazer Basic")))          // sản phẩm mới nhất
                .andExpect(content().string(containsString("/products?category=5")))     // ô danh mục Váy đầm
                .andExpect(content().string(containsString("68 Lê Lợi, Quận 1, TP.HCM"))) // hệ thống cửa hàng
                .andExpect(content().string(not(containsString("Vào trang quản trị"))));
        mvc.perform(get("/").cookie(as("staff.hn@fashion.vn")))
                .andExpect(content().string(containsString("Vào trang quản trị")));
    }

    @Test
    void everyPage_rendersForItsRoles() throws Exception {
        String[] common = {"/", "/products", "/products/ao-thun-basic-cotton", "/profile"};
        Map<String, String[]> pages = Map.of(
                "customer1@fashion.vn", new String[]{"/cart", "/orders", "/orders/7", "/orders/checkout-skip", "/chat"},
                "staff.hn@fashion.vn", new String[]{"/admin", "/admin/inventory", "/admin/orders", "/admin/orders/7", "/admin/chat"},
                "manager.dn@fashion.vn", new String[]{"/admin", "/admin/inventory?branchId=2", "/admin/orders", "/admin/orders/8", "/admin/chat"},
                "admin@fashion.vn", new String[]{"/admin", "/admin/branches", "/admin/branches/new", "/admin/categories",
                        "/admin/categories/1/edit", "/admin/products", "/admin/products/new", "/admin/products/1/edit",
                        "/admin/inventory", "/admin/orders", "/admin/orders/9", "/admin/chat"});
        for (var e : pages.entrySet()) {
            Cookie c = as(e.getKey());
            for (String url : common) {
                mvc.perform(get(url).cookie(c)).andExpect(status().isOk());
            }
            for (String url : e.getValue()) {
                if (url.endsWith("-skip")) continue; // checkout chuyển hướng khi giỏ trống
                mvc.perform(get(url).cookie(c)).andExpect(status().isOk());
            }
        }
    }

    @Test
    void anonymous_seesLoginLinks() throws Exception {
        mvc.perform(get("/")).andExpect(content().string(containsString("Đăng nhập")))
                .andExpect(content().string(containsString("Đăng ký")));
    }
}
