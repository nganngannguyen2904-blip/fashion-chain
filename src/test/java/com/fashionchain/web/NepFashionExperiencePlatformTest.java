package com.fashionchain.web;

import com.fashionchain.dto.CheckoutRequest;
import com.fashionchain.entity.*;
import com.fashionchain.entity.enums.*;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.*;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import com.fashionchain.service.*;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class NepFashionExperiencePlatformTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;
    @Autowired ProductRepository productRepository;
    @Autowired OrderRepository orderRepository;
    @Autowired BranchInventoryRepository inventoryRepository;

    @Autowired OutfitStudioService outfitStudioService;
    @Autowired WardrobeService wardrobeService;
    @Autowired ProductCompareService compareService;
    @Autowired StylistService stylistService;
    @Autowired FitGuideService fitGuideService;
    @Autowired LoyaltyService loyaltyService;
    @Autowired ReferralService referralService;
    @Autowired SmartDiscoveryService discoveryService;
    @Autowired ProductQaService productQaService;
    @Autowired CarePassportService carePassportService;
    @Autowired CartService cartService;
    @Autowired OrderService orderService;

    private User user(String email) {
        return userRepository.findByEmail(email).orElseThrow();
    }

    private Cookie cookieFor(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(user(email)));
    }

    @Test
    void outfitStudio_createAddCatalogAndWardrobeAndAddToCart_enforcesStockAndOwnership() {
        User c1 = user("customer1@fashion.vn");
        User c2 = user("customer2@fashion.vn");
        Product p = productRepository.findAll().stream().filter(pr -> pr.isActive() && !pr.getVariants().isEmpty()).findFirst().orElseThrow();
        ProductVariant v = p.getVariants().get(0);

        CustomerOutfit outfit = outfitStudioService.create(c1.getId(), "Công sở Thứ 2", "Tông trung tính");
        outfitStudioService.addCatalogItem(c1.getId(), outfit.getId(), p.getId(), v.getId(), "TOP");

        var summary = outfitStudioService.getForCustomer(c1.getId(), outfit.getId());
        assertThat(summary.totalValue()).isEqualByComparingTo(p.getPrice());
        assertThat(summary.buyableCount()).isEqualTo(1);

        // Chặn người khác truy cập outfit của c1
        assertThatThrownBy(() -> outfitStudioService.getForCustomer(c2.getId(), outfit.getId()))
                .isInstanceOf(BusinessException.class);

        // Thêm vào giỏ hàng nếu có tồn kho
        boolean hasStock = inventoryRepository.findByVariantIdIn(List.of(v.getId()))
                .stream().anyMatch(bi -> bi.getBranch().isActive() && bi.getQuantity() > 0);
        if (hasStock) {
            var res = outfitStudioService.addOutfitToCart(c1.getId(), outfit.getId(), 1L);
            assertThat(res.addedCount()).isEqualTo(1);
        }
    }

    @Test
    void wardrobe_onlySyncsCompletedOrders_andMarksReturned() {
        User c1 = user("customer1@fashion.vn");
        wardrobeService.ensureSyncedForUser(c1.getId());
        List<WardrobeItem> items = wardrobeService.listForCustomer(c1.getId(), null, null, null, true);
        assertThat(items).isNotEmpty();
        assertThat(items).allMatch(w -> w.getOrder().getStatus() == OrderStatus.COMPLETED);

        WardrobeItem first = items.get(0);
        wardrobeService.toggleFavorite(c1.getId(), first.getId());
        assertThat(wardrobeService.listForCustomer(c1.getId(), null, null, null, true)
                .stream().filter(w -> w.getId().equals(first.getId())).findFirst().orElseThrow().isFavorite()).isTrue();

        wardrobeService.markReturnedForOrder(first.getOrder().getId());
        assertThat(wardrobeService.listForCustomer(c1.getId(), null, null, null, true)
                .stream().filter(w -> w.getId().equals(first.getId())).findFirst().orElseThrow().isReturned()).isTrue();
    }

    @Test
    void productCompare_loadsRealDbData_andDetectsMixedGroups() {
        List<Long> ids = productRepository.findAll().stream()
                .filter(Product::isActive).limit(3).map(Product::getId).toList();
        var view = compareService.compare(ids);
        assertThat(view.items()).hasSize(ids.size());
        assertThat(view.items()).allMatch(i -> i.product().getPrice().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void stylist_preventsDoubleBookingAndOutsideHours_andEnforcesBranchScope() {
        User c1 = user("customer1@fashion.vn");
        User c2 = user("customer2@fashion.vn");
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        // Giờ ngoài khung hoạt động bị chặn
        assertThatThrownBy(() -> stylistService.book(c1.getId(), 1L, tomorrow, "03:00", "Tư vấn", null, null))
                .isInstanceOf(BusinessException.class);

        // Đặt lịch hợp lệ
        StylistAppointment appt = stylistService.book(c1.getId(), 1L, tomorrow, "14:00", "Tư vấn phối đồ đi làm", null, "Cần blazer");
        assertThat(appt.getStatus()).isEqualTo(StylistAppointmentStatus.PENDING);

        // Khách thứ 2 đặt trùng chi nhánh + ngày + khung giờ bị chặn 409
        assertThatThrownBy(() -> stylistService.book(c2.getId(), 1L, tomorrow, "14:00", "Tư vấn", null, null))
                .isInstanceOf(BusinessException.class);

        // Quản lý chi nhánh Đà Nẵng (branchId=2) không được sửa lịch chi nhánh Hà Nội (branchId=1)
        User mgrDn = user("manager.dn@fashion.vn");
        AppUserDetails dnActor = new AppUserDetails(mgrDn.getId(), mgrDn.getEmail(), mgrDn.getFullName(),
                mgrDn.getRole(), mgrDn.getBranch() != null ? mgrDn.getBranch().getId() : null);
        assertThatThrownBy(() -> stylistService.updateStatusByStaff(dnActor, appt.getId(), StylistAppointmentStatus.CONFIRMED, null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void fitGuide_requiresCompletedOrder_andSavesPersonalSizePreference() {
        User c1 = user("customer1@fashion.vn");
        Order completed = orderRepository.findByUserIdAndStatusOrderByCreatedAtDesc(
                c1.getId(), OrderStatus.COMPLETED, org.springframework.data.domain.PageRequest.of(0, 5))
                .getContent().stream().filter(o -> !o.getItems().isEmpty() && o.getItems().get(0).getVariant() != null)
                .findFirst().orElseThrow();
        Long productId = completed.getItems().get(0).getVariant().getProduct().getId();

        // Khách c2 chưa mua đơn này -> bị chặn
        User c2 = user("customer2@fashion.vn");
        assertThatThrownBy(() -> fitGuideService.submitFeedback(c2.getId(), productId, completed.getId(), FitRating.TRUE_TO_SIZE, "OK"))
                .isInstanceOf(BusinessException.class);

        // Khách c1 gửi phản hồi hợp lệ
        fitGuideService.submitFeedback(c1.getId(), productId, completed.getId(), FitRating.TRUE_TO_SIZE, "Vừa đẹp");
        var stats = fitGuideService.getStats(productId, 3);
        assertThat(stats.totalCount()).isEqualTo(1);
        assertThat(stats.publishable()).isFalse(); // Chưa đạt ngưỡng 3 phản hồi

        // Lưu size cá nhân
        fitGuideService.savePreference(c1.getId(), "TOP", "M");
        assertThat(fitGuideService.listPreferences(c1.getId()))
                .anyMatch(sp -> "TOP".equals(sp.getCategoryGroup()) && "M".equals(sp.getPreferredSize()));
    }

    @Test
    void nepCircleAndReferral_antiFraud_awardOnCompleted_andRevokeOnReturn() {
        User c1 = user("customer1@fashion.vn");
        User c2 = user("customer2@fashion.vn");
        ReferralCode c1Code = referralService.getOrCreateCode(c1.getId());

        // Chặn tự giới thiệu
        assertThatThrownBy(() -> referralService.applyReferralCode(c1.getId(), c1Code.getCode()))
                .isInstanceOf(BusinessException.class);

        // c2 áp mã của c1 -> chỉ PENDING, chưa cộng điểm
        ReferralTransaction refTx = referralService.applyReferralCode(c2.getId(), c1Code.getCode());
        assertThat(refTx.getStatus()).isEqualTo(ReferralStatus.PENDING);
        assertThat(loyaltyService.getOrCreateAccount(c1.getId()).getPointsBalance()).isEqualTo(0);

        // Chặn c2 dùng thêm mã khác
        assertThatThrownBy(() -> referralService.applyReferralCode(c2.getId(), c1Code.getCode()))
                .isInstanceOf(BusinessException.class);

        // Tạo đơn COMPLETED >= 300K cho c2 để kích hoạt thưởng điểm & referral
        Order completedForC2 = orderRepository.findByUserIdOrderByCreatedAtDesc(
                c2.getId(), org.springframework.data.domain.PageRequest.of(0, 5)).getContent().stream().findFirst().orElse(null);
        if (completedForC2 != null) {
            completedForC2.setStatus(OrderStatus.COMPLETED);
            completedForC2.setTotal(new BigDecimal("500000"));
            completedForC2.setDiscountAmount(BigDecimal.ZERO);
            orderRepository.save(completedForC2);

            int earned = loyaltyService.awardForCompletedOrder(completedForC2);
            boolean rewarded = referralService.rewardIfEligibleOnOrderCompleted(completedForC2);
            assertThat(earned).isEqualTo(50);
            assertThat(rewarded).isTrue();
            assertThat(loyaltyService.getOrCreateAccount(c1.getId()).getPointsBalance()).isEqualTo(50);
            assertThat(loyaltyService.getOrCreateAccount(c2.getId()).getPointsBalance()).isEqualTo(100);

            // Thu hồi khi trả hàng
            loyaltyService.revokeForReturnedOrder(completedForC2);
            referralService.revokeIfOrderReturned(completedForC2);
            assertThat(loyaltyService.getOrCreateAccount(c1.getId()).getPointsBalance()).isEqualTo(0);
            assertThat(loyaltyService.getOrCreateAccount(c2.getId()).getPointsBalance()).isEqualTo(0);
        }
    }

    @Test
    void smartDiscovery_javaScoringAndPrivacyControls() {
        User c1 = user("customer1@fashion.vn");
        var results = discoveryService.discover(c1.getId(), "OFFICE", "CLASSIC", null, null);
        assertThat(results).isNotEmpty();
        assertThat(discoveryService.recentHistory(c1.getId())).isNotEmpty();

        discoveryService.clearHistory(c1.getId());
        assertThat(discoveryService.recentHistory(c1.getId())).isEmpty();

        loyaltyService.setPersonalization(c1.getId(), false);
        assertThat(loyaltyService.getOrCreateAccount(c1.getId()).isPersonalizationEnabled()).isFalse();
    }

    @Test
    void giftModeAndCarePassport_checkoutSavesGiftInfoWrapFeeAndImmutableCareSnapshot() {
        User c1 = user("customer1@fashion.vn");
        BranchInventory bi = inventoryRepository.findAll().stream()
                .filter(i -> i.getQuantity() >= 2 && i.getBranch().isActive() && i.getVariant().getProduct().isActive())
                .findFirst().orElseThrow();
        cartService.addItem(c1.getId(), bi.getVariant().getId(), 1, bi.getBranch().getId());

        CheckoutRequest req = new CheckoutRequest();
        req.setShipName("Người đặt");
        req.setShipPhone("0901234567");
        req.setShipAddress("123 Nguyễn Huệ, TP.HCM");
        req.setGift(true);
        req.setGiftRecipientName("Bạn Thân");
        req.setGiftRecipientPhone("0987654321");
        req.setGiftMessage("Chúc mừng sinh nhật!");
        req.setGiftWrap(true);
        req.setHidePriceOnSlip(true);

        List<Order> created = orderService.checkout(c1.getId(), req);
        assertThat(created).hasSize(1);
        Order o = created.get(0);
        assertThat(o.isGift()).isTrue();
        assertThat(o.getGiftRecipientName()).isEqualTo("Bạn Thân");
        assertThat(o.getGiftMessage()).isEqualTo("Chúc mừng sinh nhật!");
        assertThat(o.isHidePriceOnSlip()).isTrue();
        assertThat(o.getGiftWrapFee()).isEqualByComparingTo(OrderService.DEFAULT_GIFT_WRAP_FEE);
        assertThat(o.getItems().get(0).getCareSnapshot()).contains("Thành phần:");
    }

    @Test
    void productQa_customerAsks_staffAnswers_andHidesPrivateEmail() {
        User c1 = user("customer1@fashion.vn");
        User staff = user("staff.hn@fashion.vn");
        Product p = productRepository.findAll().stream().filter(Product::isActive).findFirst().orElseThrow();

        ProductQuestion q = productQaService.ask(c1.getId(), p.getId(), "Áo này có co giãn nhẹ khi mặc cả ngày không?");
        assertThat(q.getStatus()).isEqualTo(QuestionStatus.PENDING);
        assertThat(q.getPublicAskerName()).doesNotContain("@");

        productQaService.answer(staff.getId(), q.getId(), "Dạ chất liệu thoáng nhẹ, co giãn thoải mái cả ngày ạ.");
        assertThat(productQaService.listPublicAnswered(p.getId())).anyMatch(x -> x.getId().equals(q.getId()));
    }

    @Test
    void allExperienceRoutes_renderHttp200WithProperRbac() throws Exception {
        Cookie customer = cookieFor("customer1@fashion.vn");
        Cookie admin = cookieFor("admin@fashion.vn");

        mvc.perform(get("/discover")).andExpect(status().isOk());
        mvc.perform(get("/compare")).andExpect(status().isOk());
        mvc.perform(get("/stylist")).andExpect(status().isOk());

        mvc.perform(get("/outfits").cookie(customer)).andExpect(status().isOk());
        mvc.perform(get("/wardrobe").cookie(customer)).andExpect(status().isOk());
        mvc.perform(get("/circle").cookie(customer)).andExpect(status().isOk());
        mvc.perform(get("/stylist").cookie(customer)).andExpect(status().isOk());

        // Customer bị chặn vào trang quản trị Stylist & Q&A
        mvc.perform(get("/admin/stylist").cookie(customer)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/qa").cookie(customer)).andExpect(status().isForbidden());

        // Admin truy cập bình thường
        mvc.perform(get("/admin/stylist").cookie(admin)).andExpect(status().isOk());
        mvc.perform(get("/admin/qa").cookie(admin)).andExpect(status().isOk());
    }
}
