package com.fashionchain.web;

import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import com.fashionchain.service.PasswordResetService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserSecurityAndPagesIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;
    @Autowired PasswordResetService passwordResetService;

    private Cookie as(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
    }

    @Test
    void lockedAccount_immediatelyBlockedEvenWithValidJwt() throws Exception {
        User customer = userRepository.findByEmail("customer2@fashion.vn").orElseThrow();
        Cookie validToken = as("customer2@fashion.vn");
        customer.setEnabled(false);
        userRepository.flush();

        mvc.perform(get("/api/auth/me").cookie(validToken)).andExpect(status().isUnauthorized());
    }

    @Test
    void login_returnsToRequestedPage_butNeverToAnotherSite() throws Exception {
        for (String[] c : new String[][]{
                {"/products/ao-thun?color=den&size=M", "/products/ao-thun?color=den&size=M"},
                {"https://evil.example", "/"}, {"//evil.example", "/"}, {"/\\evil.example", "/"}, {"/\t/evil.example", "/"}, {"/{x}", "/"}}) {
            mvc.perform(post("/auth/login").with(csrf()).param("email", "customer1@fashion.vn").param("password", "123456").param("next", c[0]))
                    .andExpect(redirectedUrl(c[1]));
        }
    }

    @Test
    void customerCannotCreateStaff_andManagerCannotEscalateToAdmin() throws Exception {
        // CUSTOMER cố gửi POST tạo nhân viên -> 403
        mvc.perform(post("/admin/users").with(csrf()).cookie(as("customer1@fashion.vn"))
                        .param("fullName", "Hacker").param("email", "h@fashion.vn").param("password", "123456").param("role", "ADMIN"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/staff").with(csrf()).cookie(as("customer1@fashion.vn"))
                        .param("fullName", "Hacker").param("email", "h@fashion.vn").param("password", "123456").param("role", "STAFF"))
                .andExpect(status().isForbidden());

        // BRANCH_MANAGER tạo STAFF cho chi nhánh mình -> OK (ép về đúng branchId của manager)
        mvc.perform(post("/admin/staff").with(csrf()).cookie(as("manager.hn@fashion.vn"))
                        .param("fullName", "Nhân viên Mới").param("email", "staff.new.hn@fashion.vn")
                        .param("password", "123456").param("role", "STAFF").param("branchId", "1"))
                .andExpect(redirectedUrl("/admin/staff?saved"));
        User created = userRepository.findByEmail("staff.new.hn@fashion.vn").orElseThrow();
        assertThat(created.getRole()).isEqualTo(Role.STAFF);
        assertThat(created.getBranch().getId()).isEqualTo(1L);

        // BRANCH_MANAGER cố gán nhân viên sang chi nhánh khác -> không được phép
        mvc.perform(post("/admin/staff").with(csrf()).cookie(as("manager.hn@fashion.vn"))
                        .param("fullName", "Cross").param("email", "cross@fashion.vn")
                        .param("password", "123456").param("role", "STAFF").param("branchId", "3"))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffCannotAccessAdminOnlyUpgradedModules() throws Exception {
        Cookie staff = as("staff.hn@fashion.vn");
        for (String path : new String[]{"/admin/vouchers", "/admin/reviews", "/admin/customers", "/admin/transfers", "/admin/users"}) {
            mvc.perform(get(path).cookie(staff)).andExpect(status().isForbidden());
        }
    }

    @Test
    void allUpgradedPagesAndApis_renderCleanly() throws Exception {
        // Public pages & APIs
        mvc.perform(get("/stores")).andExpect(status().isOk()).andExpect(content().string(containsString("Fashion Chain Hà Nội")));
        mvc.perform(get("/auth/forgot-password")).andExpect(status().isOk());
        mvc.perform(get("/api/products/suggest").param("q", "Blazer")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("ao-blazer-basic"));
        mvc.perform(get("/api/products/ao-thun-basic-cotton/quick-view")).andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("ao-thun-basic-cotton"));

        // Customer pages
        Cookie cust = as("customer1@fashion.vn");
        mvc.perform(get("/wishlist").cookie(cust)).andExpect(status().isOk());
        mvc.perform(get("/notifications").cookie(cust)).andExpect(status().isOk());
        mvc.perform(get("/profile").param("tab", "addresses").cookie(cust)).andExpect(status().isOk());
        mvc.perform(get("/profile").param("tab", "security").cookie(cust)).andExpect(status().isOk());

        // Admin pages
        Cookie admin = as("admin@fashion.vn");
        for (String url : new String[]{
                "/admin", "/admin/users", "/admin/users/new", "/admin/customers", "/admin/customers/7",
                "/admin/branches/1", "/admin/inventory/transactions",
                "/admin/transfers", "/admin/transfers/new", "/admin/transfers/1",
                "/admin/vouchers", "/admin/vouchers/new", "/admin/reviews", "/admin/returns"
        }) {
            mvc.perform(get(url).cookie(admin)).andExpect(status().isOk());
        }
    }

    @Test
    void passwordResetFlow_singleUseHashedToken() {
        String raw = passwordResetService.requestReset("customer1@fashion.vn").orElseThrow();
        passwordResetService.resetPassword(raw, "newSecret123");
        // Token đã dùng không thể dùng lại
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> passwordResetService.resetPassword(raw, "another123"))
                .isInstanceOf(com.fashionchain.exception.BusinessException.class);
    }

    @Test
    void passwordResetOtpFlow_singleUseSixDigitOtp() {
        var user = userRepository.findByEmail("customer1@fashion.vn").orElseThrow();
        String otp = passwordResetService.generateAndSaveOtp(user, "customer1@fashion.vn");
        org.assertj.core.api.Assertions.assertThat(otp).matches("\\d{6}");

        // Sai OTP bị từ chối
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> passwordResetService.resetPasswordWithOtp("customer1@fashion.vn", "000000", "newPass123"))
                .isInstanceOf(com.fashionchain.exception.BusinessException.class);

        // Đúng OTP đổi mật khẩu thành công
        passwordResetService.resetPasswordWithOtp("customer1@fashion.vn", otp, "newPass123");

        // OTP đã dùng không thể dùng lại
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> passwordResetService.resetPasswordWithOtp("customer1@fashion.vn", otp, "another123"))
                .isInstanceOf(com.fashionchain.exception.BusinessException.class);
    }
}
