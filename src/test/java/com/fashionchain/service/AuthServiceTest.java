package com.fashionchain.service;

import com.fashionchain.dto.AuthTokens;
import com.fashionchain.dto.LoginRequest;
import com.fashionchain.dto.RegisterRequest;
import com.fashionchain.entity.RefreshToken;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.exception.InvalidTokenException;
import com.fashionchain.repository.RefreshTokenRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.JwtService;
import com.fashionchain.security.JwtServiceTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    UserRepository users = mock(UserRepository.class);
    RefreshTokenRepository tokens = mock(RefreshTokenRepository.class);
    PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    JwtService jwt = new JwtService(JwtServiceTest.SECRET, Duration.ofMinutes(15));
    AuthService auth = new AuthService(users, tokens, encoder, jwt, Duration.ofDays(7));

    User customer;

    @BeforeEach
    void setUp() {
        customer = new User();
        customer.setId(7L);
        customer.setEmail("customer1@fashion.vn");
        customer.setFullName("Đặng Ngọc Anh");
        customer.setRole(Role.CUSTOMER);
        customer.setPasswordHash(encoder.encode("123456"));
        when(users.findByEmail("customer1@fashion.vn")).thenReturn(Optional.of(customer));
        when(users.save(any())).thenAnswer(i -> i.getArgument(0));
        when(tokens.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private RefreshToken stored(String raw, boolean revoked, LocalDateTime expiresAt) {
        RefreshToken t = new RefreshToken();
        t.setToken(AuthService.hash(raw));
        t.setUser(customer);
        t.setRevoked(revoked);
        t.setExpiresAt(expiresAt);
        when(tokens.findByToken(AuthService.hash(raw))).thenReturn(Optional.of(t));
        return t;
    }

    @Test
    void register_savesCustomerWithHashedPassword() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("  New@Fashion.vn ");
        req.setPassword("secret1");
        req.setFullName("Khách mới");
        User u = auth.register(req);
        assertThat(u.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(u.getEmail()).isEqualTo("new@fashion.vn");
        assertThat(encoder.matches("secret1", u.getPasswordHash())).isTrue();
        assertThat(u.getBranch()).isNull();
    }

    @Test
    void register_duplicateEmail_throws() {
        when(users.existsByEmail("customer1@fashion.vn")).thenReturn(true);
        RegisterRequest req = new RegisterRequest();
        req.setEmail("customer1@fashion.vn");
        req.setPassword("secret1");
        req.setFullName("X");
        assertThatThrownBy(() -> auth.register(req)).isInstanceOf(BusinessException.class);
        verify(users, never()).save(any());
    }

    @Test
    void login_ok_returnsTokensAndStoresHashedRefresh() {
        AuthTokens t = auth.login(new LoginRequest("Customer1@fashion.vn", "123456"));
        assertThat(jwt.parse(t.accessToken()).id()).isEqualTo(7L);
        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        verify(tokens).save(saved.capture());
        assertThat(saved.getValue().getToken()).isEqualTo(AuthService.hash(t.refreshToken()));
        assertThat(saved.getValue().getToken()).isNotEqualTo(t.refreshToken());
    }

    @Test
    void login_wrongPassword_throws() {
        assertThatThrownBy(() -> auth.login(new LoginRequest("customer1@fashion.vn", "wrong")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void login_unknownEmail_throwsSameMessage() {
        String wrongPw = catchMessage(() -> auth.login(new LoginRequest("customer1@fashion.vn", "wrong")));
        String unknown = catchMessage(() -> auth.login(new LoginRequest("nobody@fashion.vn", "123456")));
        assertThat(unknown).isEqualTo(wrongPw);
    }

    @Test
    void login_disabledUser_throws() {
        customer.setEnabled(false);
        assertThatThrownBy(() -> auth.login(new LoginRequest("customer1@fashion.vn", "123456")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void refresh_rotatesToken() {
        RefreshToken old = stored("old-token", false, LocalDateTime.now().plusDays(1));
        AuthTokens t = auth.refresh("old-token");
        assertThat(old.isRevoked()).isTrue();
        assertThat(t.refreshToken()).isNotEqualTo("old-token");
        assertThat(jwt.parse(t.accessToken()).email()).isEqualTo("customer1@fashion.vn");
    }

    @Test
    void refresh_revokedToken_rejected() {
        stored("used-token", true, LocalDateTime.now().plusDays(1));
        assertThatThrownBy(() -> auth.refresh("used-token")).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void refresh_expiredToken_rejected() {
        stored("expired-token", false, LocalDateTime.now().minusMinutes(1));
        assertThatThrownBy(() -> auth.refresh("expired-token")).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void refresh_unknownToken_rejected() {
        assertThatThrownBy(() -> auth.refresh("nope")).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void refresh_disabledUser_rejected() {
        stored("ok-token", false, LocalDateTime.now().plusDays(1));
        customer.setEnabled(false);
        assertThatThrownBy(() -> auth.refresh("ok-token")).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void logout_revokesToken() {
        RefreshToken t = stored("live-token", false, LocalDateTime.now().plusDays(1));
        auth.logout("live-token");
        assertThat(t.isRevoked()).isTrue();
    }

    @Test
    void logout_unknownOrNullToken_doesNothing() {
        auth.logout("nope");
        auth.logout(null);
    }

    private static String catchMessage(Runnable r) {
        try {
            r.run();
            return null;
        } catch (BusinessException e) {
            return e.getMessage();
        }
    }
}
