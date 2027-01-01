package com.fashionchain.web;

import com.fashionchain.dto.CartView;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import com.fashionchain.service.CartService;
import com.fashionchain.service.ProductService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Số liệu thật mà giao diện cửa hàng hiển thị: đã bán, số chi nhánh còn hàng, giỏ hàng, mua ngay, chat nổi. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StorefrontDataTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;
    @Autowired ProductService productService;
    @Autowired ProductRepository productRepository;
    @Autowired CartService cartService;
    @Autowired BranchInventoryRepository inventoryRepository;
    @Autowired JdbcTemplate jdbc;
    @Autowired jakarta.persistence.EntityManager entityManager;

    private Cookie as(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
    }

    @Test
    void cardStats_soldFromCompletedOrders_branchesFromStock() {
        var stats = productService.cardStats(productRepository.findAllById(List.of(1L, 3L)));
        Long sold1 = jdbc.queryForObject("""
                select coalesce(sum(oi.quantity),0) from order_items oi join orders o on o.id = oi.order_id
                join product_variants v on v.id = oi.variant_id where o.status = 'COMPLETED' and v.product_id = 1""", Long.class);
        assertThat(stats.sold(1L)).isEqualTo(sold1).isPositive();
        assertThat(stats.sold(3L)).isZero();

        jdbc.update("update branch_inventory set quantity = 0 where variant_id in (select id from product_variants where product_id = 3)");
        jdbc.update("update branch_inventory set quantity = 5 where branch_id = 2 and variant_id = (select min(id) from product_variants where product_id = 3)");
        assertThat(productService.cardStats(productRepository.findAllById(List.of(3L))).branchesInStock(3L)).isEqualTo(1);
    }

    @Test
    void cartLines_carryStockByBranch() {
        cartService.addItem(7L, 2L, 1); // Trắng/M: HN 0, ĐN 0, HCM 12
        CartView.CartLine line = cartService.view(7L).lines().get(0);
        assertThat(line.stockByBranch()).containsEntry(1L, 0).containsEntry(3L, 12);
    }

    @Test
    void header_showsCartLineCount_forCustomer() throws Exception {
        cartService.addItem(7L, 1L, 2);
        cartService.addItem(7L, 7L, 1);
        mvc.perform(get("/products").cookie(as("customer1@fashion.vn")))
                .andExpect(content().string(containsString("id=\"cartCount\"")))
                .andExpect(content().string(containsString(">2</span>")));
        mvc.perform(get("/products")).andExpect(content().string(not(containsString("id=\"cartCount\""))));
    }

    @Test
    void buyNow_addsAndGoesToCheckoutWithBranch() throws Exception {
        Cookie c = as("customer1@fashion.vn");
        mvc.perform(post("/cart/add").cookie(c).with(csrf()).param("variantId", "2").param("quantity", "1")
                        .param("buyNow", "true").param("branchId", "3"))
                .andExpect(redirectedUrl("/orders/checkout"));
        assertThat(cartService.view(7L).lines().get(0).branchId()).isEqualTo(3L);
    }

    @Test
    void cartPage_groupsByBranch_withShippingPerGroup() throws Exception {
        Cookie c = as("customer1@fashion.vn");
        jdbc.update("update branch_inventory set quantity = 5 where variant_id in (1, 7)");
        cartService.addItem(7L, 1L, 1, 1L);
        cartService.addItem(7L, 7L, 1, 2L);
        mvc.perform(get("/cart").cookie(c)).andExpect(status().isOk())
                .andExpect(content().string(containsString("data-branch-group=\"1\"")))
                .andExpect(content().string(containsString("data-branch-group=\"2\"")))
                .andExpect(content().string(containsString("2 đơn")));
        // tồn kho tụt sau khi thêm vào giỏ -> báo ngay trên dòng
        jdbc.update("update branch_inventory set quantity = 0 where variant_id = 1 and branch_id = 1");
        entityManager.clear(); // cập nhật bằng SQL, bỏ bản cache cũ trong transaction của test
        mvc.perform(get("/cart").cookie(c)).andExpect(content().string(containsString("Hết tại chi nhánh này")));
    }

    @Test
    void staffHeader_showsPendingOrderBadge_scopedToOwnBranch() throws Exception {
        jdbc.update("update orders set status = 'PENDING' where id in (8, 9)"); // 8: Đà Nẵng, 9: TP.HCM
        long hcm = jdbc.queryForObject("select count(*) from orders where status = 'PENDING' and branch_id = 3", Long.class);
        long all = jdbc.queryForObject("select count(*) from orders where status = 'PENDING'", Long.class);
        mvc.perform(get("/admin/orders").cookie(as("staff.hcm@fashion.vn")))
                .andExpect(content().string(containsString("data-pending=\"" + hcm + "\"")));
        mvc.perform(get("/admin/orders").cookie(as("admin@fashion.vn")))
                .andExpect(content().string(containsString("data-pending=\"" + all + "\"")));
        mvc.perform(get("/products").cookie(as("customer1@fashion.vn")))
                .andExpect(content().string(not(containsString("data-pending"))));
    }

    @Test
    void chatApi_returnsOwnConversationOnly() throws Exception {
        mvc.perform(get("/api/chat").cookie(as("customer1@fashion.vn"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(7))
                .andExpect(jsonPath("$.messages.length()").value(2));
        mvc.perform(get("/api/chat").cookie(as("staff.hn@fashion.vn"))).andExpect(status().isForbidden());
    }

    @Test
    void productCards_showRealSoldAndStockLabels() throws Exception {
        mvc.perform(get("/products/ao-thun-basic-cotton")).andExpect(content().string(containsString("Đã bán")));
        mvc.perform(get("/")).andExpect(content().string(containsString("chi nhánh")))
                .andExpect(content().string(containsString("Đã bán")));
    }
}
