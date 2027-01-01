package com.fashionchain.web;

import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.CartItemRepository;
import com.fashionchain.repository.OrderRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Luồng giỏ hàng -> đặt hàng -> xử lý đơn qua giao diện thật. Rollback sau mỗi test. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderPagesTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;
    @Autowired BranchInventoryRepository inventoryRepository;
    @Autowired CartItemRepository cartItemRepository;
    @Autowired OrderRepository orderRepository;

    private Cookie as(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
    }

    @Test
    void pickup_withoutAddress_placesOrderAtStoreAddress() throws Exception {
        Cookie c = as("customer1@fashion.vn");
        inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().setQuantity(5);
        mvc.perform(post("/cart/add").cookie(c).with(csrf()).param("variantId", "1").param("quantity", "1").param("branchId", "1"))
                .andExpect(redirectedUrl("/cart?added"));

        // Nhận tại cửa hàng: khách không cần nhập địa chỉ giao hàng
        String location = mvc.perform(post("/orders/checkout").cookie(c).with(csrf())
                        .param("shipName", "An").param("shipPhone", "0912345678").param("shipAddress", "")
                        .param("deliveryMethod", "PICKUP").param("paymentMethod", "COD"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertThat(location).matches("/orders/\\d+\\?placed");
        Long id = Long.valueOf(location.replaceAll("\\D", ""));
        assertThat(orderRepository.findById(id).orElseThrow().getShipAddress()).startsWith("Nhận tại Fashion Chain Hà Nội");

        // Giao tận nơi vẫn bắt buộc địa chỉ
        mvc.perform(post("/cart/add").cookie(c).with(csrf()).param("variantId", "1").param("quantity", "1").param("branchId", "1"));
        mvc.perform(post("/orders/checkout").cookie(c).with(csrf())
                        .param("shipName", "An").param("shipPhone", "0912345678").param("shipAddress", "")
                        .param("deliveryMethod", "STANDARD"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Vui lòng nhập địa chỉ giao hàng")));
    }

    @Test
    void vnpayOrder_canBePaidAgain_onlyByOwner_andNotAfterCancel() throws Exception {
        Cookie c = as("customer1@fashion.vn");
        inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().setQuantity(5);
        mvc.perform(post("/cart/add").cookie(c).with(csrf()).param("variantId", "1").param("quantity", "1").param("branchId", "1"));
        String firstPay = mvc.perform(post("/orders/checkout").cookie(c).with(csrf())
                        .param("shipName", "An").param("shipPhone", "0912345678").param("shipAddress", "Hà Nội")
                        .param("paymentMethod", "VNPAY"))
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(firstPay).startsWith("/payments/demo/");
        String cancelled = mvc.perform(post(firstPay).cookie(c).with(csrf()).param("approve", "false"))
                .andReturn().getResponse().getRedirectedUrl();
        String order = cancelled.replace("?payFailed", "");

        mvc.perform(get(order).cookie(c)).andExpect(content().string(containsString("Thanh toán lại")));
        assertThat(mvc.perform(post(order + "/pay").cookie(c).with(csrf())).andReturn().getResponse().getRedirectedUrl())
                .startsWith("/payments/demo/").isNotEqualTo(firstPay);
        mvc.perform(post(order + "/pay").cookie(as("customer2@fashion.vn")).with(csrf())).andExpect(status().is4xxClientError());

        mvc.perform(post(order + "/cancel").cookie(c).with(csrf())).andExpect(redirectedUrl(order + "?saved"));
        mvc.perform(post(order + "/pay").cookie(c).with(csrf())).andExpect(status().isOk())
                .andExpect(content().string(containsString("không cần thanh toán lại")));
    }

    @Test
    void checkout_keepsShippingFeeElementForLiveTotals() throws Exception {
        Cookie c = as("customer1@fashion.vn");
        inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().setQuantity(5);
        mvc.perform(post("/cart/add").cookie(c).with(csrf()).param("variantId", "1").param("quantity", "1").param("branchId", "1"));
        mvc.perform(get("/orders/checkout").cookie(c)).andExpect(content().string(containsString("id=\"summaryShip\"")));
    }

    @Test
    void customer_cartCheckoutAndCancel() throws Exception {
        Cookie c = as("customer1@fashion.vn");
        inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().setQuantity(5);

        mvc.perform(post("/cart/add").cookie(c).with(csrf()).param("variantId", "1").param("quantity", "2"))
                .andExpect(redirectedUrl("/cart?added"));
        mvc.perform(get("/cart").cookie(c)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Áo thun Basic Cotton")))
                .andExpect(content().string(containsString("398.000 ₫")));
        mvc.perform(get("/orders/checkout").cookie(c)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Phí vận chuyển")));

        // thiếu thông tin giao hàng -> ở lại form, báo lỗi
        mvc.perform(post("/orders/checkout").cookie(c).with(csrf()).param("shipName", "").param("shipPhone", "123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Vui lòng nhập địa chỉ giao hàng")));

        String location = mvc.perform(post("/orders/checkout").cookie(c).with(csrf())
                        .param("shipName", "An").param("shipPhone", "0912345678").param("shipAddress", "Hà Nội").param("branchId", "1"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertThat(location).matches("/orders/\\d+\\?placed");
        String detail = location.replace("?placed", "");
        mvc.perform(get(location).cookie(c)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Đặt hàng thành công")))
                .andExpect(content().string(containsString("Chờ xác nhận")));
        mvc.perform(get("/orders").cookie(c)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Fashion Chain Hà Nội")));

        mvc.perform(post(detail + "/cancel").cookie(c).with(csrf())).andExpect(redirectedUrl(detail + "?saved"));
        assertThat(inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().getQuantity()).isEqualTo(5);
    }

    @Test
    void cart_overStock_showsError() throws Exception {
        mvc.perform(post("/cart/add").cookie(as("customer1@fashion.vn")).with(csrf()).param("variantId", "2").param("quantity", "50"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chỉ còn 12")));
    }

    @Test
    void otherCustomersOrder_404() throws Exception {
        mvc.perform(get("/orders/2").cookie(as("customer1@fashion.vn"))).andExpect(status().isNotFound());
    }

    @Test
    void staffCannotUseCart() throws Exception {
        mvc.perform(get("/cart").cookie(as("staff.hn@fashion.vn"))).andExpect(status().isForbidden());
    }

    @Test
    void staff_processOwnBranchOrder_notOthers() throws Exception {
        Cookie hcm = as("staff.hcm@fashion.vn");
        mvc.perform(get("/admin/orders").cookie(hcm)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Fashion Chain TP.HCM")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Fashion Chain Hà Nội</td>"))));
        mvc.perform(get("/admin/orders/9").cookie(hcm)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Chuyển sang: Đã xác nhận")));
        mvc.perform(post("/admin/orders/9/status").cookie(hcm).with(csrf()).param("status", "CONFIRMED"))
                .andExpect(redirectedUrl("/admin/orders/9?saved"));
        assertThat(orderRepository.findById(9L).orElseThrow().getStatus()).isEqualTo(OrderStatus.CONFIRMED);

        // bỏ bước -> báo lỗi trên trang; đơn chi nhánh khác -> 403
        mvc.perform(post("/admin/orders/9/status").cookie(hcm).with(csrf()).param("status", "COMPLETED"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Không thể chuyển đơn")));
        mvc.perform(get("/admin/orders/7").cookie(hcm)).andExpect(status().isForbidden());
        mvc.perform(post("/admin/orders/7/status").cookie(hcm).with(csrf()).param("status", "COMPLETED"))
                .andExpect(status().isForbidden());
    }

    @Test
    void dashboard_rendersForAdminAndManager() throws Exception {
        mvc.perform(get("/admin").cookie(as("admin@fashion.vn"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("toàn chuỗi")))
                .andExpect(content().string(containsString("monthlyChart")));
        mvc.perform(get("/admin").param("year", "2026").cookie(as("manager.dn@fashion.vn"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Doanh thu theo chi nhánh")));
        mvc.perform(get("/admin/orders").param("status", "PENDING").param("branchId", "3").cookie(as("admin@fashion.vn")))
                .andExpect(status().isOk());
    }
}
