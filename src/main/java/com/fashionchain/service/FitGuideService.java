package com.fashionchain.service;

import com.fashionchain.entity.CustomerSizePreference;
import com.fashionchain.entity.Order;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.ProductFitFeedback;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.FitRating;
import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class FitGuideService {

    public static final int DEFAULT_MIN_FEEDBACK_THRESHOLD = 3;

    private final ProductFitFeedbackRepository feedbackRepository;
    private final CustomerSizePreferenceRepository sizePrefRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public FitGuideService(ProductFitFeedbackRepository feedbackRepository,
                           CustomerSizePreferenceRepository sizePrefRepository,
                           OrderRepository orderRepository,
                           ProductRepository productRepository,
                           UserRepository userRepository) {
        this.feedbackRepository = feedbackRepository;
        this.sizePrefRepository = sizePrefRepository;
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    public record FitStats(
            int totalCount,
            boolean publishable,
            int minThreshold,
            int smallPercent,
            int trueToSizePercent,
            int largePercent,
            List<ProductFitFeedback> feedbacks
    ) {}

    @Transactional(readOnly = true)
    public FitStats getStats(Long productId) {
        return getStats(productId, DEFAULT_MIN_FEEDBACK_THRESHOLD);
    }

    @Transactional(readOnly = true)
    public FitStats getStats(Long productId, int minThreshold) {
        List<ProductFitFeedback> list = feedbackRepository.findByProductIdOrderByCreatedAtDesc(productId);
        int total = list.size();
        boolean publishable = total >= minThreshold;
        if (total == 0) {
            return new FitStats(0, false, minThreshold, 0, 0, 0, list);
        }
        long small = list.stream().filter(f -> f.getFitRating() == FitRating.RUNS_SMALL).count();
        long exact = list.stream().filter(f -> f.getFitRating() == FitRating.TRUE_TO_SIZE).count();
        long large = list.stream().filter(f -> f.getFitRating() == FitRating.RUNS_LARGE).count();
        int pSmall = (int) Math.round(small * 100.0 / total);
        int pExact = (int) Math.round(exact * 100.0 / total);
        int pLarge = Math.max(0, 100 - pSmall - pExact);
        return new FitStats(total, publishable, minThreshold, pSmall, pExact, pLarge, list);
    }

    /** Chỉ cho phép khách đã có đơn COMPLETED chứa sản phẩm này gửi phản hồi form dáng. */
    @Transactional
    public ProductFitFeedback submitFeedback(Long userId, Long productId, Long orderId, FitRating rating, String note) {
        if (rating == null) {
            throw new BusinessException("Vui lòng chọn cảm nhận phom dáng");
        }
        Order order = orderRepository.findWithItemsById(orderId)
                .filter(o -> o.getUser().getId().equals(userId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng hợp lệ"));
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new BusinessException("Chỉ đơn hàng đã hoàn thành mới được gửi đánh giá phom dáng");
        }
        boolean containsProduct = order.getItems().stream()
                .anyMatch(i -> i.getVariant() != null && i.getVariant().getProduct().getId().equals(productId));
        if (!containsProduct) {
            throw new BusinessException("Đơn hàng này không chứa sản phẩm đang đánh giá");
        }
        if (feedbackRepository.existsByProductIdAndUserIdAndOrderId(productId, userId, orderId)) {
            throw new BusinessException("Bạn đã gửi phản hồi phom dáng cho sản phẩm này trong đơn hàng này");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));

        ProductFitFeedback fb = new ProductFitFeedback();
        fb.setProduct(product);
        fb.setUser(user);
        fb.setOrder(order);
        fb.setFitRating(rating);
        fb.setNote(StringUtils.hasText(note) ? note.trim() : null);
        return feedbackRepository.save(fb);
    }

    @Transactional(readOnly = true)
    public List<CustomerSizePreference> listPreferences(Long userId) {
        return sizePrefRepository.findByUserIdOrderByCategoryGroupAsc(userId);
    }

    @Transactional
    public CustomerSizePreference savePreference(Long userId, String categoryGroup, String preferredSize) {
        if (!StringUtils.hasText(categoryGroup) || !StringUtils.hasText(preferredSize)) {
            throw new BusinessException("Vui lòng chọn nhóm trang phục và kích cỡ");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
        String group = categoryGroup.trim().toUpperCase();
        CustomerSizePreference pref = sizePrefRepository.findByUserIdAndCategoryGroup(userId, group)
                .orElseGet(() -> {
                    CustomerSizePreference p = new CustomerSizePreference();
                    p.setUser(user);
                    p.setCategoryGroup(group);
                    return p;
                });
        pref.setPreferredSize(preferredSize.trim().toUpperCase());
        return sizePrefRepository.save(pref);
    }
}
