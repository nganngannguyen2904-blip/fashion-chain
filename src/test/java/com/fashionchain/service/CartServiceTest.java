package com.fashionchain.service;

import com.fashionchain.dto.CartView;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Dữ liệu mẫu: user 7 = customer1, biến thể 1 = Áo thun Basic Trắng/S (199.000đ). */
@SpringBootTest
@Transactional
class CartServiceTest {

    static final long CUSTOMER = 7L, VARIANT = 1L;

    @Autowired CartService cartService;
    @Autowired BranchInventoryRepository inventoryRepository;
    @Autowired ProductRepository productRepository;

    @BeforeEach
    void stock() {
        // tổng tồn các chi nhánh = 10
        inventoryRepository.findByVariantIdAndBranchId(VARIANT, 1L).orElseThrow().setQuantity(4);
        inventoryRepository.findByVariantIdAndBranchId(VARIANT, 2L).orElseThrow().setQuantity(0);
        inventoryRepository.findByVariantIdAndBranchId(VARIANT, 3L).orElseThrow().setQuantity(6);
    }

    @Test
    void addItem_sameVariant_mergesQuantity() {
        cartService.addItem(CUSTOMER, VARIANT, 2);
        cartService.addItem(CUSTOMER, VARIANT, 3);
        CartView cart = cartService.view(CUSTOMER);
        assertThat(cart.lines()).hasSize(1);
        assertThat(cart.lines().get(0).quantity()).isEqualTo(5);
        assertThat(cart.total()).isEqualByComparingTo(new BigDecimal("995000"));
        assertThat(cart.count()).isEqualTo(5);
    }

    @Test
    void addItem_invalidQuantity_rejected() {
        assertThatThrownBy(() -> cartService.addItem(CUSTOMER, VARIANT, 0)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> cartService.addItem(CUSTOMER, VARIANT, -1)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> cartService.addItem(CUSTOMER, VARIANT, 100)).isInstanceOf(BusinessException.class);
        assertThat(cartService.view(CUSTOMER).lines()).isEmpty();
    }

    @Test
    void addItem_moreThanBranchStock_rejected() {
        cartService.addItem(CUSTOMER, VARIANT, 5); // tự chọn TP.HCM (6)
        assertThatThrownBy(() -> cartService.addItem(CUSTOMER, VARIANT, 3))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Chỉ còn 6");
        assertThat(cartService.view(CUSTOMER).lines().get(0).quantity()).isEqualTo(5);
    }

    @Test
    void addItem_unknownOrHiddenProduct_rejected() {
        assertThatThrownBy(() -> cartService.addItem(CUSTOMER, 999999L, 1)).isInstanceOf(BusinessException.class);
        productRepository.findById(1L).orElseThrow().setActive(false);
        assertThatThrownBy(() -> cartService.addItem(CUSTOMER, VARIANT, 1)).isInstanceOf(BusinessException.class);
    }

    @Test
    void updateQuantity_andRemove() {
        cartService.addItem(CUSTOMER, VARIANT, 1);
        cartService.updateQuantity(CUSTOMER, VARIANT, 6);
        assertThat(cartService.view(CUSTOMER).lines().get(0).quantity()).isEqualTo(6);
        assertThatThrownBy(() -> cartService.updateQuantity(CUSTOMER, VARIANT, 11)).isInstanceOf(BusinessException.class);
        cartService.remove(CUSTOMER, VARIANT);
        assertThat(cartService.view(CUSTOMER).lines()).isEmpty();
    }
}
