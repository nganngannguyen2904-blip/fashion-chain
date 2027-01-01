package com.fashionchain.service;

import com.fashionchain.dto.ReturnForm;
import com.fashionchain.dto.ReviewForm;
import com.fashionchain.entity.ReturnRequest;
import com.fashionchain.entity.Review;
import com.fashionchain.entity.enums.ReturnStatus;
import com.fashionchain.entity.enums.ReturnType;
import com.fashionchain.entity.enums.ReviewStatus;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.security.AppUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class WishlistReviewReturnTest {

    static final AppUserDetails ADMIN = new AppUserDetails(1L, "admin@fashion.vn", "Admin", Role.ADMIN, null);
    static final AppUserDetails STAFF_HN = new AppUserDetails(5L, "staff.hn@fashion.vn", "Staff HN", Role.STAFF, 1L);

    @Autowired WishlistService wishlistService;
    @Autowired ReviewService reviewService;
    @Autowired ReturnService returnService;
    @Autowired BranchInventoryRepository inventoryRepository;

    @Test
    void wishlist_toggleAddRemove_noDuplicates() {
        long initial = wishlistService.count(7L);
        assertThat(wishlistService.toggle(7L, 2L)).isTrue();
        assertThat(wishlistService.count(7L)).isEqualTo(initial + 1);
        // Thêm trùng không tăng count
        wishlistService.add(7L, 2L);
        assertThat(wishlistService.count(7L)).isEqualTo(initial + 1);
        // Bỏ yêu thích
        assertThat(wishlistService.toggle(7L, 2L)).isFalse();
        assertThat(wishlistService.count(7L)).isEqualTo(initial);
    }

    @Test
    void review_onlyCompletedBuyer_andNoDuplicates() {
        // User 7 đã mua product 7 (Sơ mi Kẻ caro Flannel, variant 40) trong đơn COMPLETED #1
        ReviewForm f = new ReviewForm();
        f.setOrderId(1L);
        f.setRating(4);
        f.setComment("Rất đẹp và mềm");

        Review saved = reviewService.create(7L, 7L, f, null);
        assertThat(saved.getRating()).isEqualTo(4);
        assertThat(reviewService.summary(7L).count()).isGreaterThanOrEqualTo(1);

        // Đánh giá lặp trên cùng đơn -> bị chặn
        assertThatThrownBy(() -> reviewService.create(7L, 7L, f, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("đã đánh giá");

        // User 8 không sở hữu đơn 1 -> bị chặn
        assertThatThrownBy(() -> reviewService.create(8L, 7L, f, null))
                .isInstanceOf(BusinessException.class);

        // Admin phản hồi & ẩn đánh giá
        reviewService.moderate(saved.getId(), ReviewStatus.HIDDEN, "Cảm ơn góp ý");
        assertThat(saved.getStatus()).isEqualTo(ReviewStatus.HIDDEN);
        assertThat(saved.getAdminReply()).isEqualTo("Cảm ơn góp ý");
    }

    @Test
    void returnWorkflow_doesNotRestockOnSubmit_restocksOnlyAfterPhysicalReceipt() {
        // Đơn 1: COMPLETED tại HN (branch 1), order_item 1 = variant 1, qty 2
        int stockBefore = inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().getQuantity();

        ReturnForm form = new ReturnForm();
        form.setOrderItemId(1L);
        form.setQuantity(1);
        form.setType(ReturnType.RETURN);
        form.setReason("Không vừa kích cỡ");
        form.setDescription("Mình muốn trả 1 áo size S");

        ReturnRequest rr = returnService.submit(7L, 1L, form, null);
        assertThat(rr.getStatus()).isEqualTo(ReturnStatus.PENDING);
        // KHÔNG tự động tăng kho khi khách mới gửi yêu cầu!
        assertThat(inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().getQuantity())
                .isEqualTo(stockBefore);

        returnService.approve(STAFF_HN, rr.getId(), "Vui lòng gửi về 25 Tràng Tiền");
        returnService.confirmReceived(STAFF_HN, rr.getId(), "Đã nhận hàng nguyên tem");
        assertThat(inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().getQuantity())
                .isEqualTo(stockBefore);

        returnService.confirmRestock(STAFF_HN, rr.getId());
        assertThat(inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().getQuantity())
                .isEqualTo(stockBefore + 1);

        // Chống cộng kho lặp
        assertThatThrownBy(() -> returnService.confirmRestock(STAFF_HN, rr.getId()))
                .isInstanceOf(BusinessException.class);

        returnService.confirmRefund(ADMIN, rr.getId(), "Đã hoàn tiền chuyển khoản");
        assertThat(returnService.getForStaff(ADMIN, rr.getId()).getStatus()).isEqualTo(ReturnStatus.REFUNDED);
    }
}
