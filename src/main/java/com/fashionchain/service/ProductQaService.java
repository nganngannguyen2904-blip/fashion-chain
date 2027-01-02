package com.fashionchain.service;

import com.fashionchain.entity.Product;
import com.fashionchain.entity.ProductQuestion;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.NotificationType;
import com.fashionchain.entity.enums.QuestionStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.ProductQuestionRepository;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProductQaService {

    private final ProductQuestionRepository questionRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public ProductQaService(ProductQuestionRepository questionRepository,
                            ProductRepository productRepository,
                            UserRepository userRepository,
                            NotificationService notificationService) {
        this.questionRepository = questionRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<ProductQuestion> listPublicAnswered(Long productId) {
        return questionRepository.findByProductIdAndStatusOrderByCreatedAtDesc(productId, QuestionStatus.ANSWERED);
    }

    @Transactional
    public ProductQuestion ask(Long userId, Long productId, String questionText) {
        if (!StringUtils.hasText(questionText) || questionText.trim().length() < 5) {
            throw new BusinessException("Câu hỏi cần tối thiểu 5 ký tự để nhân viên hỗ trợ chính xác");
        }
        String cleaned = questionText.trim();
        if (cleaned.length() > 600) {
            throw new BusinessException("Câu hỏi tối đa 600 ký tự");
        }
        Product product = productRepository.findById(productId)
                .filter(Product::isActive)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản"));

        ProductQuestion q = new ProductQuestion();
        q.setProduct(product);
        q.setUser(user);
        q.setQuestion(cleaned);
        q.setStatus(QuestionStatus.PENDING);
        return questionRepository.save(q);
    }

    @Transactional(readOnly = true)
    public List<ProductQuestion> listForAdmin(QuestionStatus status) {
        return status == null
                ? questionRepository.findAllByOrderByCreatedAtDesc()
                : questionRepository.findByStatusOrderByCreatedAtDesc(status);
    }

    @Transactional
    public ProductQuestion answer(Long staffUserId, Long questionId, String answerText) {
        if (!StringUtils.hasText(answerText)) {
            throw new BusinessException("Vui lòng nhập nội dung trả lời");
        }
        ProductQuestion q = questionRepository.findById(questionId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy câu hỏi"));
        User staff = userRepository.findById(staffUserId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy nhân viên"));
        q.setAnswer(answerText.trim());
        q.setAnsweredBy(staff);
        q.setAnsweredAt(LocalDateTime.now());
        q.setStatus(QuestionStatus.ANSWERED);
        ProductQuestion saved = questionRepository.save(q);

        notificationService.notify(q.getUser().getId(),
                "NẾP đã trả lời câu hỏi của bạn về sản phẩm " + q.getProduct().getName(),
                "/products/" + q.getProduct().getSlug() + "#product-qa",
                NotificationType.SYSTEM);
        return saved;
    }

    @Transactional
    public ProductQuestion moderate(Long questionId, QuestionStatus status) {
        ProductQuestion q = questionRepository.findById(questionId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy câu hỏi"));
        q.setStatus(status);
        return questionRepository.save(q);
    }
}
