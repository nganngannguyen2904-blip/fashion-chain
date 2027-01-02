package com.fashionchain.service;

import com.fashionchain.dto.CheckoutRequest;
import com.fashionchain.dto.VoucherForm;
import com.fashionchain.entity.Order;
import com.fashionchain.entity.Voucher;
import com.fashionchain.entity.enums.DiscountType;
import com.fashionchain.entity.enums.VoucherScope;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.OrderRepository;
import com.fashionchain.repository.VoucherRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class VoucherServiceTest {

    @Autowired VoucherService voucherService;
    @Autowired OrderService orderService;
    @Autowired CartService cartService;
    @Autowired VoucherRepository voucherRepository;
    @Autowired OrderRepository orderRepository;
    @Autowired JdbcTemplate jdbc;

    final List<Long> createdOrders = Collections.synchronizedList(new ArrayList<>());
    final List<Long> createdVouchers = Collections.synchronizedList(new ArrayList<>());

    @AfterEach
    void cleanup() {
        createdOrders.forEach(id -> {
            jdbc.update("delete from notifications where link = ?", "/admin/orders/" + id);
            jdbc.update("delete from inventory_transactions where reference_type = 'ORDER' and reference_id = ?", id);
            jdbc.update("delete from voucher_usages where order_id = ?", id);
            orderRepository.deleteById(id);
        });
        createdVouchers.forEach(id -> {
            jdbc.update("delete from voucher_usages where voucher_id = ?", id);
            voucherRepository.deleteById(id);
        });
        jdbc.update("delete from cart_items where user_id in (7, 8)");
        jdbc.update("update branch_inventory set quantity = 12 where branch_id = 3 and variant_id = 2");
        createdOrders.clear();
        createdVouchers.clear();
    }

    private Voucher createVoucher(String code, DiscountType type, long value, long minOrder, Integer maxUses) {
        VoucherForm f = new VoucherForm();
        f.setCode(code);
        f.setName("Test " + code);
        f.setDiscountType(type);
        f.setDiscountValue(BigDecimal.valueOf(value));
        f.setMinOrderAmount(BigDecimal.valueOf(minOrder));
        f.setMaxDiscount(type == DiscountType.PERCENT ? BigDecimal.valueOf(100_000) : null);
        f.setStartAt(LocalDateTime.now().minusDays(1));
        f.setEndAt(LocalDateTime.now().plusDays(10));
        f.setMaxUses(maxUses);
        f.setPerUserLimit(1);
        f.setScopeType(VoucherScope.ALL);
        f.setActive(true);
        Voucher v = voucherService.create(f);
        createdVouchers.add(v.getId());
        return v;
    }

    @Test
    void checkoutWithVoucher_appliesDiscountAndSnapshotsOnOrder() {
        Voucher v = createVoucher("TEST20PCT", DiscountType.PERCENT, 20, 100_000, 10);
        jdbc.update("update branch_inventory set quantity = 10 where branch_id = 3 and variant_id = 2");
        cartService.addItem(7L, 2L, 2, 3L); // 2 * 199.000 = 398.000 -> 20% = 79.600

        CheckoutRequest req = new CheckoutRequest();
        req.setShipName("An");
        req.setShipPhone("0912345678");
        req.setShipAddress("Hà Nội");
        req.setVoucherCode("test20pct");

        List<Order> orders = orderService.checkout(7L, req);
        orders.forEach(o -> createdOrders.add(o.getId()));
        Order o = orders.get(0);

        assertThat(o.getVoucherCode()).isEqualTo("TEST20PCT");
        assertThat(o.getDiscountAmount()).isEqualByComparingTo("79600");
        assertThat(o.getGrandTotal()).isEqualByComparingTo("348400"); // 398000 - 79600 + 30000
        assertThat(voucherRepository.findById(v.getId()).orElseThrow().getUsedCount()).isEqualTo(1);
    }

    @Test
    void concurrentCheckout_sameSingleUseVoucher_onlyOneSucceeds() throws Exception {
        Voucher v = createVoucher("RACEONLY1", DiscountType.FIXED, 50_000, 100_000, 1);
        jdbc.update("update branch_inventory set quantity = 10 where branch_id = 3 and variant_id = 2");
        cartService.addItem(7L, 2L, 1, 3L);
        cartService.addItem(8L, 2L, 1, 3L);

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<String>> futures = new ArrayList<>();
        for (long uid : new long[]{7L, 8L}) {
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    CheckoutRequest req = new CheckoutRequest();
                    req.setShipName("Khách");
                    req.setShipPhone("0912345678");
                    req.setShipAddress("Địa chỉ");
                    req.setVoucherCode("RACEONLY1");
                    orderService.checkout(uid, req).forEach(o -> createdOrders.add(o.getId()));
                    return "OK";
                } catch (BusinessException e) {
                    return "FAIL";
                }
            }));
        }
        start.countDown();
        List<String> outcomes = new ArrayList<>();
        for (Future<String> f : futures) {
            outcomes.add(f.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(outcomes).containsExactlyInAnyOrder("OK", "FAIL");
        assertThat(voucherRepository.findById(v.getId()).orElseThrow().getUsedCount()).isEqualTo(1);
    }

    @Test
    void expiredVoucher_rejectedOnCheckout() {
        VoucherForm f = new VoucherForm();
        f.setCode("EXPIRED99");
        f.setName("Expired");
        f.setDiscountType(DiscountType.FIXED);
        f.setDiscountValue(BigDecimal.valueOf(20_000));
        f.setStartAt(LocalDateTime.now().minusDays(10));
        f.setEndAt(LocalDateTime.now().minusDays(1));
        Voucher v = voucherService.create(f);
        createdVouchers.add(v.getId());

        cartService.addItem(7L, 2L, 1, 3L);
        CheckoutRequest req = new CheckoutRequest();
        req.setShipName("An");
        req.setShipPhone("0912345678");
        req.setShipAddress("HN");
        req.setVoucherCode("EXPIRED99");

        assertThatThrownBy(() -> orderService.checkout(7L, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("hết hạn");
    }
}
