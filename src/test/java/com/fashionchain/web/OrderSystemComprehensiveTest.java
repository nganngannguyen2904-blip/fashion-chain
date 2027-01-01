package com.fashionchain.web;

import com.fashionchain.entity.Voucher;
import com.fashionchain.entity.enums.DiscountType;
import com.fashionchain.entity.enums.VoucherScope;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.OrderRepository;
import com.fashionchain.repository.UserAddressRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.repository.VoucherRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import com.fashionchain.service.CartService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Kiểm thử bổ sung: thêm địa chỉ tại checkout, FREESHIP, BRANCH-scoped voucher, lọc tab My Orders & Mua lại. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderSystemComprehensiveTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;
    @Autowired UserAddressRepository addressRepository;
    @Autowired VoucherRepository voucherRepository;
    @Autowired BranchInventoryRepository inventoryRepository;
    @Autowired OrderRepository orderRepository;
    @Autowired CartService cartService;

    private Cookie as(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
    }

    @Test
    void checkout_addNewAddressViaApi_customerAllowedStaffForbidden() throws Exception {
        String body = """
                {"recipientName":"Nguyễn Thị B","phone":"0911222333","city":"TP. Hồ Chí Minh","ward":"Phường Bến Nghé","addressLine":"68 Lê Lợi","defaultAddress":true}
                """;
        mvc.perform(post("/api/addresses").with(csrf()).cookie(as("staff.hn@fashion.vn"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());

        Long customerId = userRepository.findByEmail("customer1@fashion.vn").orElseThrow().getId();
        int before = addressRepository.findByUserIdOrderByDefaultAddressDescCreatedAtDesc(customerId).size();

        mvc.perform(post("/api/addresses").with(csrf()).cookie(as("customer1@fashion.vn"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.recipientName").value("Nguyễn Thị B"));

        assertThat(addressRepository.findByUserIdOrderByDefaultAddressDescCreatedAtDesc(customerId)).hasSize(before + 1);
    }

    @Test
    void freeshipVoucher_discountsShippingFeeAndRejectsWhenPickup() throws Exception {
        Voucher fs = new Voucher();
        fs.setCode("TESTFREE");
        fs.setName("Miễn phí ship test");
        fs.setDiscountType(DiscountType.FREESHIP);
        fs.setDiscountValue(BigDecimal.valueOf(30000));
        fs.setMinOrderAmount(BigDecimal.valueOf(100000));
        fs.setStartAt(LocalDateTime.now().minusDays(1));
        fs.setEndAt(LocalDateTime.now().plusDays(10));
        fs.setPerUserLimit(5);
        fs.setScopeType(VoucherScope.ALL);
        fs.setActive(true);
        voucherRepository.save(fs);

        Cookie c = as("customer1@fashion.vn");
        Long customerId = userRepository.findByEmail("customer1@fashion.vn").orElseThrow().getId();
        inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().setQuantity(10);
        cartService.addItem(customerId, 1L, 1, 1L); // 199.000₫ (< 500k -> ship 30.000₫)

        mvc.perform(get("/api/vouchers/preview").cookie(c).param("code", "TESTFREE").param("deliveryMethod", "STANDARD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.discountAmount").value(30000));

        // Nhận tại cửa hàng (ship = 0) -> không cần dùng FREESHIP
        mvc.perform(get("/api/vouchers/preview").cookie(c).param("code", "TESTFREE").param("deliveryMethod", "PICKUP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false));
    }

    @Test
    void branchScopedVoucher_appliesOnlyToAssignedBranch() throws Exception {
        Voucher hnOnly = new Voucher();
        hnOnly.setCode("HANOI50K");
        hnOnly.setName("Ưu đãi riêng chi nhánh Hà Nội");
        hnOnly.setDiscountType(DiscountType.FIXED);
        hnOnly.setDiscountValue(BigDecimal.valueOf(50000));
        hnOnly.setMinOrderAmount(BigDecimal.valueOf(100000));
        hnOnly.setStartAt(LocalDateTime.now().minusDays(1));
        hnOnly.setEndAt(LocalDateTime.now().plusDays(10));
        hnOnly.setPerUserLimit(3);
        hnOnly.setScopeType(VoucherScope.BRANCH);
        hnOnly.setScopeId(1L); // Chỉ chi nhánh 1 (Hà Nội)
        hnOnly.setActive(true);
        voucherRepository.save(hnOnly);

        Cookie c = as("customer1@fashion.vn");
        Long customerId = userRepository.findByEmail("customer1@fashion.vn").orElseThrow().getId();
        inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().setQuantity(10);
        inventoryRepository.findByVariantIdAndBranchId(1L, 3L).orElseThrow().setQuantity(10);

        // Giỏ hàng chọn chi nhánh 3 (TP.HCM) -> bị từ chối
        cartService.addItem(customerId, 1L, 1, 3L);
        mvc.perform(get("/api/vouchers/preview").cookie(c).param("code", "HANOI50K"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false));

        // Đổi sang chi nhánh 1 (Hà Nội) -> hợp lệ (-50.000₫)
        cartService.changeBranch(customerId, 1L, 1L);
        mvc.perform(get("/api/vouchers/preview").cookie(c).param("code", "HANOI50K"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.discountAmount").value(50000));
    }

    @Test
    void myOrders_statusTabsAndReorder_workCleanly() throws Exception {
        Cookie c = as("customer1@fashion.vn");
        mvc.perform(get("/orders").cookie(c).param("status", "COMPLETED"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hoàn tất")));
        mvc.perform(get("/orders").cookie(c).param("tab", "returns"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đổi / Trả hàng")));

        // Đặt 1 đơn rồi bấm Mua lại -> sản phẩm được thêm lại vào giỏ
        inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().setQuantity(10);
        mvc.perform(post("/cart/add").cookie(c).with(csrf()).param("variantId", "1").param("quantity", "1").param("branchId", "1"));
        String placed = mvc.perform(post("/orders/checkout").cookie(c).with(csrf())
                        .param("shipName", "An").param("shipPhone", "0912345678").param("shipAddress", "Hà Nội"))
                .andReturn().getResponse().getRedirectedUrl();
        String orderUrl = placed.replace("?placed", "");

        mvc.perform(post(orderUrl + "/reorder").cookie(c).with(csrf()))
                .andExpect(redirectedUrl("/cart?added"));
        Long customerId = userRepository.findByEmail("customer1@fashion.vn").orElseThrow().getId();
        assertThat(cartService.lineCount(customerId)).isGreaterThan(0);
    }
}
