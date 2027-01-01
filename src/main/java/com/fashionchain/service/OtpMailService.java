package com.fashionchain.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Dịch vụ gửi mã OTP đặt lại mật khẩu qua Email SMTP thực tế (Gmail SMTP / Spring Mail).
 * Không giả lập gửi thành công nếu chưa cấu hình MAIL_USERNAME và MAIL_PASSWORD.
 */
@Service
public class OtpMailService {

    private static final Logger log = LoggerFactory.getLogger(OtpMailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailUsername;
    private final String mailPassword;

    public OtpMailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                          @Value("${spring.mail.username:}") String mailUsername,
                          @Value("${spring.mail.password:}") String mailPassword) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailUsername = mailUsername;
        this.mailPassword = mailPassword;
    }

    public boolean isConfigured() {
        return mailSenderProvider.getIfAvailable() != null
                && StringUtils.hasText(mailUsername)
                && StringUtils.hasText(mailPassword);
    }

    public void sendPasswordResetOtp(String toEmail, String otpCode, int ttlMinutes) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null || !isConfigured()) {
            throw new IllegalStateException("SMTP chưa được cấu hình");
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailUsername);
        message.setTo(toEmail);
        message.setSubject("[NẾP Fashion Chain] Mã OTP đặt lại mật khẩu của bạn");
        message.setText(
                "Xin chào,\n\n"
                + "Mã xác thực OTP để đặt lại mật khẩu tài khoản NẾP Fashion Chain của bạn là:\n\n"
                + "    " + otpCode + "\n\n"
                + "Mã có hiệu lực trong " + ttlMinutes + " phút và chỉ sử dụng được một lần.\n"
                + "Nếu bạn không yêu cầu đặt lại mật khẩu, vui lòng bỏ qua email này.\n\n"
                + "Trân trọng,\nNẾP Fashion Chain"
        );
        sender.send(message);
        log.info("Đã gửi email OTP đặt lại mật khẩu tới {}", toEmail);
    }
}
