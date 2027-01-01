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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class AuthService {

    private static final String BAD_CREDENTIALS = "Email hoặc mật khẩu không đúng";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Duration refreshTtl;

    public AuthService(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService,
                       @Value("${app.jwt.refresh-ttl}") Duration refreshTtl) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTtl = refreshTtl;
    }

    /** Đăng ký luôn tạo tài khoản CUSTOMER; nhân viên do ADMIN tạo. */
    @Transactional
    public User register(RegisterRequest req) {
        String email = normalizeEmail(req.getEmail());
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("Email đã được sử dụng");
        }
        User user = new User();
        user.setEmail(email);
        user.setFullName(req.getFullName().trim());
        user.setPhone(StringUtils.hasText(req.getPhone()) ? req.getPhone().trim() : null);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRole(Role.CUSTOMER);
        return userRepository.save(user);
    }

    @Transactional
    public AuthTokens login(LoginRequest req) {
        User user = userRepository.findByEmail(normalizeEmail(req.getEmail()))
                .filter(u -> passwordEncoder.matches(req.getPassword(), u.getPasswordHash()))
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, BAD_CREDENTIALS));
        if (!user.isEnabled()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Tài khoản đã bị khóa");
        }
        return issueTokens(user);
    }

    /** Đổi refresh token cũ lấy cặp token mới (rotate): token cũ bị revoke, không dùng lại được. */
    @Transactional
    public AuthTokens refresh(String rawRefreshToken) {
        if (!StringUtils.hasText(rawRefreshToken)) {
            throw new InvalidTokenException();
        }
        RefreshToken stored = refreshTokenRepository.findByToken(hash(rawRefreshToken))
                .filter(RefreshToken::isUsable)
                .orElseThrow(InvalidTokenException::new);
        User user = stored.getUser();
        if (!user.isEnabled()) {
            throw new InvalidTokenException();
        }
        stored.setRevoked(true);
        return issueTokens(user);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (!StringUtils.hasText(rawRefreshToken)) {
            return;
        }
        refreshTokenRepository.findByToken(hash(rawRefreshToken)).ifPresent(t -> t.setRevoked(true));
    }

    private AuthTokens issueTokens(User user) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken token = new RefreshToken();
        token.setToken(hash(raw)); // DB chỉ giữ SHA-256: lộ DB không dùng được token
        token.setUser(user);
        token.setExpiresAt(LocalDateTime.now().plus(refreshTtl));
        refreshTokenRepository.save(token);

        return new AuthTokens(jwtService.generateAccessToken(user), raw);
    }

    static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
