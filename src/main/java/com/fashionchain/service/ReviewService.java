package com.fashionchain.service;

import com.fashionchain.dto.ReviewForm;
import com.fashionchain.dto.UploadedImage;
import com.fashionchain.entity.Order;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.Review;
import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.entity.enums.ReviewStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.OrderRepository;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.repository.ReviewRepository;
import com.fashionchain.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ImageService imageService;

    public ReviewService(ReviewRepository reviewRepository, OrderRepository orderRepository,
                         ProductRepository productRepository, UserRepository userRepository,
                         ImageService imageService) {
        this.reviewRepository = reviewRepository;
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.imageService = imageService;
    }

    @Transactional(readOnly = true)
    public Page<Review> listApproved(Long productId, Pageable pageable) {
        return reviewRepository.findByProductIdAndStatusOrderByCreatedAtDesc(productId, ReviewStatus.APPROVED, pageable);
    }

    @Transactional(readOnly = true)
    public RatingSummary summary(Long productId) {
        Object[] row = reviewRepository.ratingSummary(productId);
        if (row == null || row.length == 0) {
            return new RatingSummary(0.0, 0L);
        }
        Object[] data = (row[0] instanceof Object[]) ? (Object[]) row[0] : row;
        if (data.length < 2) {
            return new RatingSummary(0.0, 0L);
        }
        double avg = data[0] == null ? 0.0 : ((Number) data[0]).doubleValue();
        long count = data[1] == null ? 0L : ((Number) data[1]).longValue();
        return new RatingSummary(Math.round(avg * 10.0) / 10.0, count);
    }

    /** Các đơn COMPLETED chứa sản phẩm này mà khách hàng chưa đánh giá. */
    @Transactional(readOnly = true)
    public List<Order> eligibleOrders(Long userId, Long productId) {
        return orderRepository.findCompletedOrdersContainingProduct(userId, productId).stream()
                .filter(o -> !reviewRepository.existsByUserIdAndProductIdAndOrderId(userId, productId, o.getId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Review> listByCustomer(Long userId) {
        return reviewRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public Page<Review> adminSearch(ReviewStatus status, Integer rating, String keyword, Pageable pageable) {
        return reviewRepository.adminSearch(status, rating, StringUtils.hasText(keyword) ? keyword.trim() : null, pageable);
    }

    /**
     * Chỉ cho phép khách hàng đã mua sản phẩm trong đơn COMPLETED đánh giá, mỗi đơn 1 lần.
     */
    @Transactional
    public Review create(Long userId, Long productId, ReviewForm form, MultipartFile image) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        Order order = orderRepository.findWithItemsById(form.getOrderId())
                .filter(o -> o.getUser().getId().equals(userId))
                .orElseThrow(() -> new BusinessException(HttpStatus.FORBIDDEN, "Đơn hàng không hợp lệ"));
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new BusinessException("Chỉ có thể đánh giá sản phẩm từ đơn hàng đã hoàn tất");
        }
        boolean boughtProduct = order.getItems().stream()
                .anyMatch(i -> i.getVariant() != null && i.getVariant().getProduct().getId().equals(productId));
        if (!boughtProduct) {
            throw new BusinessException("Đơn hàng này không chứa sản phẩm cần đánh giá");
        }
        if (reviewRepository.existsByUserIdAndProductIdAndOrderId(userId, productId, order.getId())) {
            throw new BusinessException("Bạn đã đánh giá sản phẩm này cho đơn hàng " + order.getCode());
        }

        UploadedImage uploaded = (image != null && !image.isEmpty()) ? imageService.upload(image, "reviews") : null;
        Review r = new Review();
        r.setProduct(product);
        r.setUser(userRepository.getReferenceById(userId));
        r.setOrder(order);
        r.setRating(form.getRating());
        r.setComment(StringUtils.hasText(form.getComment()) ? form.getComment().trim() : null);
        if (uploaded != null) {
            r.setImageUrl(uploaded.url());
            r.setImagePublicId(uploaded.publicId());
        }
        r.setStatus(ReviewStatus.APPROVED);
        return reviewRepository.save(r);
    }

    @Transactional
    public void moderate(Long reviewId, ReviewStatus status, String adminReply) {
        Review r = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy đánh giá"));
        if (status != null) {
            r.setStatus(status);
        }
        if (adminReply != null) {
            String trimmed = adminReply.trim();
            r.setAdminReply(trimmed.isEmpty() ? null : trimmed);
            r.setRepliedAt(trimmed.isEmpty() ? null : LocalDateTime.now());
        }
    }

    public record RatingSummary(double average, long count) {}
}
