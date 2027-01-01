package com.fashionchain.service;

import com.fashionchain.dto.CheckoutRequest;
import com.fashionchain.entity.Order;
import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.CartItemRepository;
import com.fashionchain.repository.OrderRepository;
import com.fashionchain.security.AppUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Dữ liệu mẫu: user 7 = customer1. Biến thể 1 = Áo thun Basic Trắng/S (199.000đ),
 * biến thể 7 = Áo thun Oversize Đen/S (259.000đ). Mỗi test tự đặt tồn kho rồi rollback.
 */
@SpringBootTest
@Transactional
class OrderServiceTest {

    static final long CUSTOMER = 7L, A = 1L, B = 7L;
    static final AppUserDetails ADMIN = new AppUserDetails(1L, "admin@fashion.vn", "Admin", Role.ADMIN, null);
    static final AppUserDetails STAFF_HN = new AppUserDetails(5L, "staff.hn@fashion.vn", "Staff", Role.STAFF, 1L);
    static final AppUserDetails STAFF_HCM = new AppUserDetails(6L, "staff.hcm@fashion.vn", "Staff", Role.STAFF, 3L);

    @Autowired OrderService orderService;
    @Autowired CartService cartService;
    @Autowired BranchInventoryRepository inventoryRepository;
    @Autowired CartItemRepository cartItemRepository;
    @Autowired OrderRepository orderRepository;

    private void stock(long variantId, int hn, int dn, int hcm) {
        inventoryRepository.findByVariantIdAndBranchId(variantId, 1L).orElseThrow().setQuantity(hn);
        inventoryRepository.findByVariantIdAndBranchId(variantId, 2L).orElseThrow().setQuantity(dn);
        inventoryRepository.findByVariantIdAndBranchId(variantId, 3L).orElseThrow().setQuantity(hcm);
        inventoryRepository.flush();
    }

    private int stockAt(long variantId, long branchId) {
        return inventoryRepository.findByVariantIdAndBranchId(variantId, branchId).orElseThrow().getQuantity();
    }

    private static CheckoutRequest req() {
        CheckoutRequest r = new CheckoutRequest();
        r.setShipName("Đặng Ngọc Anh");
        r.setShipPhone("0912345678");
        r.setShipAddress("15 Nguyễn Trãi, Hà Nội");
        return r;
    }

    private static Order single(List<Order> orders) {
        assertThat(orders).hasSize(1);
        return orders.get(0);
    }

    @Test
    void checkout_chosenBranch_usesIt() {
        stock(A, 0, 5, 5);
        cartService.addItem(CUSTOMER, A, 2, 3L);
        Order o = single(orderService.checkout(CUSTOMER, req()));
        assertThat(o.getBranch().getId()).isEqualTo(3L);
        assertThat(stockAt(A, 3L)).isEqualTo(3);
        assertThat(stockAt(A, 2L)).isEqualTo(5);
    }

    @Test
    void addItem_noBranch_picksBranchWithMostStock_lowestIdOnTie() {
        stock(A, 0, 5, 5);
        cartService.addItem(CUSTOMER, A, 1);
        Order o = single(orderService.checkout(CUSTOMER, req()));
        assertThat(o.getBranch().getId()).isEqualTo(2L);
        assertThat(stockAt(A, 2L)).isEqualTo(4);
    }

    @Test
    void checkout_snapshotsItemsTotalAndClearsCart() {
        stock(A, 5, 0, 0);
        stock(B, 5, 0, 0);
        cartService.addItem(CUSTOMER, A, 2);
        cartService.addItem(CUSTOMER, B, 1);
        Order o = single(orderService.checkout(CUSTOMER, req()));

        Order saved = orderService.getForCustomer(CUSTOMER, o.getId());
        assertThat(saved.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(saved.getCode()).matches("FC\\d{6}\\d{4}");
        assertThat(saved.getTotal()).isEqualByComparingTo(new BigDecimal("657000"));
        assertThat(saved.getItems()).extracting(i -> i.getProductName() + "|" + i.getColor() + "|" + i.getSize() + "|" + i.getQuantity())
                .containsExactlyInAnyOrder("Áo thun Basic Cotton|Trắng|S|2", "Áo thun Oversize Graphic|Đen|S|1");
        assertThat(cartItemRepository.findByUserId(CUSTOMER)).isEmpty();
    }

    @Test
    void checkout_splitsOneOrderPerBranch_withShippingFee() {
        stock(A, 5, 0, 0);
        stock(B, 0, 5, 0);
        cartService.addItem(CUSTOMER, A, 1, 1L);   // 199.000 < 500.000 -> phí 30.000
        cartService.addItem(CUSTOMER, B, 2, 2L);   // 518.000 >= 500.000 -> miễn phí
        List<Order> orders = orderService.checkout(CUSTOMER, req());
        assertThat(orders).extracting(o -> o.getBranch().getId() + "|" + o.getTotal().toPlainString() + "|" + o.getShippingFee().toPlainString())
                .containsExactly("1|199000|30000", "2|518000|0");
        assertThat(orders.get(0).getGrandTotal()).isEqualByComparingTo("229000");
        assertThat(stockAt(A, 1L)).isEqualTo(4);
        assertThat(stockAt(B, 2L)).isEqualTo(3);
        assertThat(cartItemRepository.findByUserId(CUSTOMER)).isEmpty();
    }

    @Test
    void checkout_oneBranchRanOut_rollsBackEverything() {
        stock(A, 5, 0, 0);
        stock(B, 0, 5, 0);
        cartService.addItem(CUSTOMER, A, 1, 1L);
        cartService.addItem(CUSTOMER, B, 1, 2L);
        stock(B, 0, 0, 0); // người khác vừa mua hết ở Đà Nẵng
        long ordersBefore = orderRepository.count();
        assertThatThrownBy(() -> orderService.checkout(CUSTOMER, req()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Áo thun Oversize Graphic").hasMessageContaining("Fashion Chain Đà Nẵng");
        assertThat(stockAt(A, 1L)).isEqualTo(5);
        assertThat(orderRepository.count()).isEqualTo(ordersBefore);
        assertThat(cartItemRepository.findByUserId(CUSTOMER)).hasSize(2);
    }

    @Test
    void addItem_chosenBranchLacksStock_throws() {
        stock(A, 0, 5, 0);
        assertThatThrownBy(() -> cartService.addItem(CUSTOMER, A, 1, 1L))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Fashion Chain Hà Nội");
    }

    @Test
    void changeBranch_movesLine_onlyIfEnoughStock() {
        stock(A, 5, 1, 0);
        cartService.addItem(CUSTOMER, A, 2, 1L);
        assertThatThrownBy(() -> cartService.changeBranch(CUSTOMER, A, 2L)).isInstanceOf(BusinessException.class);
        stock(A, 5, 3, 0);
        cartService.changeBranch(CUSTOMER, A, 2L);
        assertThat(cartService.view(CUSTOMER).lines().get(0).branchId()).isEqualTo(2L);
    }

    @Test
    void checkout_emptyCart_throws() {
        assertThatThrownBy(() -> single(orderService.checkout(CUSTOMER, req())))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Giỏ hàng trống");
    }

    @Test
    void cancel_restoresStock() {
        stock(A, 5, 0, 0);
        cartService.addItem(CUSTOMER, A, 2);
        Order o = single(orderService.checkout(CUSTOMER, req()));
        orderService.cancelByCustomer(CUSTOMER, o.getId());
        assertThat(orderService.getForCustomer(CUSTOMER, o.getId()).getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(stockAt(A, 1L)).isEqualTo(5);
    }

    @Test
    void cancel_shippingOrder_rejected() {
        // đơn mẫu 7 của customer1 đang SHIPPING
        assertThatThrownBy(() -> orderService.cancelByCustomer(CUSTOMER, 7L)).isInstanceOf(BusinessException.class);
    }

    @Test
    void customer_cannotSeeOrCancelOthersOrder() {
        // đơn mẫu 2 thuộc customer2
        assertThatThrownBy(() -> orderService.getForCustomer(CUSTOMER, 2L))
                .extracting(e -> ((BusinessException) e).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThatThrownBy(() -> orderService.cancelByCustomer(CUSTOMER, 8L))
                .extracting(e -> ((BusinessException) e).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void updateStatus_validTransition_ok() {
        // đơn mẫu 9: PENDING tại TP.HCM
        orderService.updateStatus(STAFF_HCM, 9L, OrderStatus.CONFIRMED);
        orderService.updateStatus(STAFF_HCM, 9L, OrderStatus.SHIPPING);
        orderService.updateStatus(STAFF_HCM, 9L, OrderStatus.COMPLETED);
        assertThat(orderRepository.findById(9L).orElseThrow().getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    private int notificationsOf(long userId) {
        return jdbc.queryForObject("select count(*) from notifications where user_id = ?", Integer.class, userId);
    }

    @Test
    void checkout_notifiesBranchStaff_statusChange_notifiesCustomer() {
        stock(A, 0, 0, 5);
        cartService.addItem(CUSTOMER, A, 1);
        int staffBefore = notificationsOf(6L), managerBefore = notificationsOf(4L), customerBefore = notificationsOf(CUSTOMER);
        Order o = single(orderService.checkout(CUSTOMER, req()));
        assertThat(notificationsOf(6L)).isEqualTo(staffBefore + 1);
        assertThat(notificationsOf(4L)).isEqualTo(managerBefore + 1);
        orderService.updateStatus(STAFF_HCM, o.getId(), OrderStatus.CONFIRMED);
        assertThat(notificationsOf(CUSTOMER)).isEqualTo(customerBefore + 1);
        orderService.cancelByCustomer(CUSTOMER, o.getId());
        assertThat(notificationsOf(6L)).isEqualTo(staffBefore + 2);
    }

    @Test
    void updateStatus_skipStep_rejected() {
        assertThatThrownBy(() -> orderService.updateStatus(STAFF_HCM, 9L, OrderStatus.COMPLETED))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> orderService.updateStatus(ADMIN, 1L, OrderStatus.CANCELLED)) // đã COMPLETED
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void updateStatus_otherBranch_forbidden() {
        assertThatThrownBy(() -> orderService.updateStatus(STAFF_HN, 9L, OrderStatus.CONFIRMED))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(orderRepository.findById(9L).orElseThrow().getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void admin_canUpdateAnyBranch_andCancelRestoresStock() {
        // đơn mẫu 8: CONFIRMED tại Đà Nẵng, 1 x biến thể 110
        int before = stockAt(110L, 2L);
        orderService.updateStatus(ADMIN, 8L, OrderStatus.CANCELLED);
        assertThat(stockAt(110L, 2L)).isEqualTo(before + 1);
    }
}
