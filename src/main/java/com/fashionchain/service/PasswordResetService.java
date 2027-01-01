package com.fashionchain.service;

import com.fashionchain.entity.PasswordResetToken;
import com.fashionchain.entity.User;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.PasswordResetTokenRepository;
import com.fashionchain.repository.RefreshTokenRepository;
import com.fashionchain.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;

/**
 * Quên mật khẩu bảo mật:
 * - Luồng chính: gửi mã OTP 6 chữ số qua Gmail SMTP (Spring Mail), lưu SHA-256 hash, hiệu lực 10 phút, dùng 1 lần.
 * - Giữ tương thích phương thức requestReset / resetPassword cho token link nội bộ.
 */
@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int LINK_TTL_MINUTES = 30;
    public static final int OTP_TTL_MINUTES = 10;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenRepository refreshTokenRepository;
    private final OtpMailService otpMailService;

    public PasswordResetService(UserRepository userRepository, PasswordResetTokenRepository tokenRepository,
                                PasswordEncoder passwordEncoder, RefreshTokenRepository refreshTokenRepository,
                                OtpMailService otpMailService) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenRepository = refreshTokenRepository;
        this.otpMailService = otpMailService;
    }

    /**
     * Bước 1: Tạo mã OTP 6 số và gửi thật qua Gmail SMTP (không giả lập nếu chưa cấu hình SMTP).
     */
    @Transactional
    public void requestOtp(String email) {
        if (!StringUtils.hasText(email)) {
            throw new BusinessException("Vui lòng nhập email đã đăng ký");
        }
        if (!otpMailService.isConfigured()) {
            throw new BusinessException(
                    "Chưa cấu hình Gmail SMTP (spring.mail.username & spring.mail.password trong application-local.yml) nên chưa thể gửi mã OTP thật.");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        Optional<User> opt = userRepository.findByEmail(normalizedEmail).filter(User::isEnabled);
        if (opt.isEmpty()) {
            // Không lộ thông tin email tồn tại hay không khi SMTP đã hoạt động
            return;
        }

        User user = opt.get();
        String otp = generateAndSaveOtp(user, normalizedEmail);
        try {
            otpMailService.sendPasswordResetOtp(normalizedEmail, otp, OTP_TTL_MINUTES);
        } catch (MailException ex) {
            log.error("Gửi email OTP thất bại tới {}: {}", normalizedEmail, ex.getMessage());
            throw new BusinessException("Không thể gửi email OTP qua SMTP. Vui lòng kiểm tra lại Gmail App Password trong application-local.yml.");
        }
    }

    /**
     * Tạo và lưu hash OTP 6 chữ số (dùng chung cho requestOtp và kiểm thử tích hợp).
     */
    @Transactional
    public String generateAndSaveOtp(User user, String normalizedEmail) {
        tokenRepository.invalidateActiveByUserId(user.getId());
        String otp = String.format("%06d", RANDOM.nextInt(1_000_000));
        PasswordResetToken entity = new PasswordResetToken();
        entity.setUser(user);
        entity.setTokenHash(AuthService.hash(otpKey(normalizedEmail, otp)));
        entity.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_TTL_MINUTES));
        tokenRepository.save(entity);
        log.info("Password reset OTP generated for userId={} (valid {} min)", user.getId(), OTP_TTL_MINUTES);
        return otp;
    }

    /**
     * Bước 2: Xác thực mã OTP 6 chữ số và đặt mật khẩu mới (BCrypt) + thu hồi toàn bộ refresh token.
     */
    @Transactional
    public void resetPasswordWithOtp(String email, String otp, String newPassword) {
        if (!StringUtils.hasText(email)) {
            throw new BusinessException("Vui lòng nhập email đã đăng ký");
        }
        if (!StringUtils.hasText(otp) || !otp.trim().matches("\\d{6}")) {
            throw new BusinessException("Mã OTP phải gồm đúng 6 chữ số");
        }
        if (!StringUtils.hasText(newPassword) || newPassword.length() < 6) {
            throw new BusinessException("Mật khẩu mới phải từ 6 ký tự trở lên");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        String hash = AuthService.hash(otpKey(normalizedEmail, otp.trim()));
        PasswordResetToken token = tokenRepository.findByTokenHash(hash)
                .filter(PasswordResetToken::isUsable)
                .orElseThrow(() -> new BusinessException("Mã OTP không đúng, đã hết hạn hoặc đã được sử dụng"));

        User user = token.getUser();
        if (!user.isEnabled()) {
            throw new BusinessException("Tài khoản đã bị khóa");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        token.setUsed(true);
        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    private static String otpKey(String normalizedEmail, String otp) {
        return "OTP:" + normalizedEmail + ":" + otp;
    }

    /**
     * Tạo token đặt lại mật khẩu (tương thích ngược với luồng token link).
     */
    @Transactional
    public Optional<String> requestReset(String email) {
        if (!StringUtils.hasText(email)) {
            return Optional.empty();
        }
        Optional<User> opt = userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(User::isEnabled);
        if (opt.isEmpty()) {
            return Optional.empty();
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        PasswordResetToken entity = new PasswordResetToken();
        entity.setUser(opt.get());
        entity.setTokenHash(AuthService.hash(rawToken));
        entity.setExpiresAt(LocalDateTime.now().plusMinutes(LINK_TTL_MINUTES));
        tokenRepository.save(entity);
        log.info("Password reset token generated for userId={} (valid {} min)", opt.get().getId(), LINK_TTL_MINUTES);
        return Optional.of(rawToken);
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (!StringUtils.hasText(rawToken)) {
            throw new BusinessException("Liên kết đặt lại mật khẩu không hợp lệ");
        }
        if (!StringUtils.hasText(newPassword) || newPassword.length() < 6) {
            throw new BusinessException("Mật khẩu mới phải từ 6 ký tự trở lên");
        }
        PasswordResetToken token = tokenRepository.findByTokenHash(AuthService.hash(rawToken.trim()))
                .filter(PasswordResetToken::isUsable)
                .orElseThrow(() -> new BusinessException("Liên kết đặt lại mật khẩu đã hết hạn hoặc đã được sử dụng"));
        User user = token.getUser();
        if (!user.isEnabled()) {
            throw new BusinessException("Tài khoản đã bị khóa");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        token.setUsed(true);
        refreshTokenRepository.revokeAllByUserId(user.getId());
    }
}
