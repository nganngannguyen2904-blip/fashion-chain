package com.fashionchain.web;

import com.fashionchain.dto.CheckoutRequest;
import com.fashionchain.entity.Order;
import com.fashionchain.entity.OrderItem;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.ProductColor;
import com.fashionchain.entity.ProductVariant;
import com.fashionchain.entity.enums.DeliveryMethod;
import com.fashionchain.entity.enums.PaymentMethod;
import com.fashionchain.repository.ProductColorRepository;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.repository.ProductVariantRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import com.fashionchain.service.CartService;
import com.fashionchain.service.OrderService;
import com.fashionchain.service.ProductColorService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Kiểm thử end-to-end đồng bộ ảnh theo màu:
 * Product Detail -> Quick View -> Cart -> Checkout -> Order Snapshot (bất biến khi Admin đổi ảnh sau đó) -> Fallback màu thiếu ảnh.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ColorImageSyncEndToEndTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;
    @Autowired ProductRepository productRepository;
    @Autowired ProductColorRepository colorRepository;
    @Autowired ProductVariantRepository variantRepository;
    @Autowired ProductColorService productColorService;
    @Autowired CartService cartService;
    @Autowired OrderService orderService;

    private Cookie as(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
    }

    @Test
    void fullFlow_colorImagesIsolated_cartCheckoutAndOrderSnapshotImmutable() throws Exception {
        Product linenShirt = productRepository.findWithVariantsById(6L).orElseThrow();
        productColorService.syncColorsForProduct(linenShirt);

        ProductColor beige = colorRepository.findByProductIdAndColorCode(linenShirt.getId(), "be").orElseThrow();
        ProductColor white = colorRepository.findByProductIdAndColorCode(linenShirt.getId(), "trang").orElseThrow();

        String beigeImg1 = "/images/products/ao-so-mi-linen-co-tau-be-1.jpg";
        String beigeImg2 = "/images/products/ao-so-mi-linen-co-tau-be-2.jpg";
        String whiteImg1 = "/images/products/ao-so-mi-linen-co-tau-trang-1.jpg";
        productColorService.addColorImageByUrl(linenShirt.getId(), beige.getId(), beigeImg1);
        productColorService.addColorImageByUrl(linenShirt.getId(), beige.getId(), beigeImg2);
        productColorService.addColorImageByUrl(linenShirt.getId(), white.getId(), whiteImg1);

        // 1. Gallery từng màu tách biệt hoàn toàn (không lẫn ảnh màu Trắng vào Be và ngược lại)
        var media = productColorService.buildProductMedia(linenShirt);
        var beigeGroup = media.colors().stream().filter(c -> c.code().equals("be")).findFirst().orElseThrow();
        var whiteGroup = media.colors().stream().filter(c -> c.code().equals("trang")).findFirst().orElseThrow();
        assertThat(beigeGroup.resolvedImages()).extracting(i -> i.url()).contains(beigeImg1, beigeImg2).doesNotContain(whiteImg1);
        assertThat(whiteGroup.resolvedImages()).extracting(i -> i.url()).contains(whiteImg1).doesNotContain(beigeImg1);

        // 2. Detail page với ?color=be và Quick View API trả đúng ảnh từng màu
        mvc.perform(get("/products/so-mi-linen-co-tau").param("color", "be"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(beigeImg1)));
        mvc.perform(get("/api/products/so-mi-linen-co-tau/quick-view"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(beigeImg1)))
                .andExpect(content().string(containsString(whiteImg1)));

        // 3. Thêm biến thể màu Be, size M vào giỏ -> Cart & Checkout hiển thị đúng ảnh màu Be (không phải Trắng)
        ProductVariant beigeM = linenShirt.getVariants().stream()
                .filter(v -> v.getColor().equalsIgnoreCase("Be") && v.getSize().equalsIgnoreCase("M"))
                .findFirst().orElseThrow();
        Long customerId = userRepository.findByEmail("customer1@fashion.vn").orElseThrow().getId();
        cartService.addItem(customerId, beigeM.getId(), 1);

        var cart = cartService.view(customerId);
        assertThat(cart.lines()).hasSize(1);
        assertThat(cart.lines().get(0).color()).isEqualTo("Be");
        assertThat(cart.lines().get(0).size()).isEqualTo("M");
        assertThat(cart.lines().get(0).imageUrl()).isEqualTo(beigeImg1);

        Cookie customerCookie = as("customer1@fashion.vn");
        mvc.perform(get("/cart").cookie(customerCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(beigeImg1)));
        mvc.perform(get("/orders/checkout").cookie(customerCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(beigeImg1)));

        // 4. Đặt hàng -> OrderItem snapshot đúng màu, size, SKU và ảnh màu Be
        CheckoutRequest req = new CheckoutRequest();
        req.setShipName("Đặng Ngọc Anh");
        req.setShipPhone("0912345678");
        req.setShipAddress("25 Tràng Tiền, Hà Nội");
        req.setDeliveryMethod(DeliveryMethod.STANDARD);
        req.setPaymentMethod(PaymentMethod.COD);
        List<Order> orders = orderService.checkout(customerId, req);
        assertThat(orders).hasSize(1);
        OrderItem bought = orders.get(0).getItems().get(0);
        assertThat(bought.getColor()).isEqualTo("Be");
        assertThat(bought.getSize()).isEqualTo("M");
        assertThat(bought.getSku()).isEqualTo(beigeM.getSku());
        assertThat(bought.getImageUrl()).isEqualTo(beigeImg1);

        // 5. Admin đổi ảnh sản phẩm sau khi đặt -> đơn hàng cũ vẫn giữ nguyên ảnh màu Be đã snapshot
        linenShirt.setImageUrl("/images/products/ao-so-mi-oxford-dai-tay-trang-1.jpg");
        productRepository.save(linenShirt);
        assertThat(bought.getImageUrl()).isEqualTo(beigeImg1);

        mvc.perform(get("/orders/" + orders.get(0).getId()).cookie(customerCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(beigeImg1)))
                .andExpect(content().string(containsString(beigeM.getSku())));
    }

    @Test
    void colorWithoutOwnImages_fallsBackToGeneralImageNeverOtherColor() {
        Product p = productRepository.findWithVariantsById(1L).orElseThrow();
        productColorService.syncColorsForProduct(p);
        ProductColor black = colorRepository.findByProductIdAndColorCode(p.getId(), "den").orElseThrow();
        ProductColor white = colorRepository.findByProductIdAndColorCode(p.getId(), "trang").orElseThrow();

        String onlyBlackImg = "/images/products/ao-thun-basic-cotton-den-1.jpg";
        productColorService.addColorImageByUrl(p.getId(), black.getId(), onlyBlackImg);

        // Màu Trắng chưa có ảnh riêng -> usingFallback = true và KHÔNG BAO GIỜ lấy ảnh màu Đen
        var media = productColorService.buildProductMedia(p);
        var whiteGroup = media.colors().stream().filter(c -> c.id().equals(white.getId())).findFirst().orElseThrow();
        assertThat(whiteGroup.usingFallback()).isTrue();
        assertThat(whiteGroup.primaryImageUrl()).isNotEqualTo(onlyBlackImg);
        assertThat(whiteGroup.resolvedImages()).extracting(i -> i.url()).doesNotContain(onlyBlackImg);
    }
}
