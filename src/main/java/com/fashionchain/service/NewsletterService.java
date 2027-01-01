package com.fashionchain.service;

import com.fashionchain.entity.NewsletterSubscriber;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.NewsletterSubscriberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Service
public class NewsletterService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");

    private final NewsletterSubscriberRepository subscriberRepository;

    public NewsletterService(NewsletterSubscriberRepository subscriberRepository) {
        this.subscriberRepository = subscriberRepository;
    }

    @Transactional
    public String subscribe(String rawEmail) {
        String email = rawEmail == null ? "" : rawEmail.trim().toLowerCase();
        if (email.isEmpty() || email.length() > 160 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BusinessException("Vui lòng nhập địa chỉ email hợp lệ");
        }
        var existing = subscriberRepository.findByEmailIgnoreCase(email);
        if (existing.isPresent()) {
            NewsletterSubscriber sub = existing.get();
            if (!sub.isActive()) {
                sub.setActive(true);
                subscriberRepository.save(sub);
                return "Chào mừng bạn quay lại nhận bản tin từ NẾP.";
            }
            return "Email này đã đăng ký nhận bản tin NẾP trước đó.";
        }
        NewsletterSubscriber sub = new NewsletterSubscriber();
        sub.setEmail(email);
        sub.setActive(true);
        subscriberRepository.save(sub);
        return "Đăng ký thành công! Bạn sẽ sớm nhận tin về bộ sưu tập mới và ưu đãi từ NẾP.";
    }
}
