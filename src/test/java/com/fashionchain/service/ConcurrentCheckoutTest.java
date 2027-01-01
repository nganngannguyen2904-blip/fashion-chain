package com.fashionchain.service;

import com.fashionchain.dto.CheckoutRequest;
import com.fashionchain.entity.Order;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.CartItemRepository;
import com.fashionchain.repository.OrderRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Hai khách cùng đặt món cuối cùng: chỉ một đơn thành công, kho không âm.
 * Không dùng @Transactional vì 2 luồng phải commit thật; @AfterEach trả DB về như cũ.
 */
@SpringBootTest
class ConcurrentCheckoutTest {

    static final long VARIANT = 2L; // Áo thun Basic Trắng/M, dữ liệu mẫu: HN 0, ĐN 0, HCM 12
    static final long HCM = 3L;

    @Autowired OrderService orderService;
    @Autowired CartService cartService;
    @Autowired BranchInventoryRepository inventoryRepository;
    @Autowired CartItemRepository cartItemRepository;
    @Autowired OrderRepository orderRepository;
    @Autowired JdbcTemplate jdbc;

    final List<Long> createdOrders = Collections.synchronizedList(new ArrayList<>());
    int originalStock;

    @AfterEach
    void restore() {
        createdOrders.forEach(id -> {
            jdbc.update("delete from notifications where link = ?", "/admin/orders/" + id);
            orderRepository.deleteById(id);
        });
        jdbc.update("delete from cart_items where user_id in (7, 8)");
        jdbc.update("update branch_inventory set quantity = ? where branch_id = ? and variant_id = ?", originalStock, HCM, VARIANT);
    }

    @Test
    void checkout_concurrentLastItem_onlyOneSucceeds() throws Exception {
        originalStock = jdbc.queryForObject(
                "select quantity from branch_inventory where branch_id = ? and variant_id = ?", Integer.class, HCM, VARIANT);
        jdbc.update("update branch_inventory set quantity = 1 where branch_id = ? and variant_id = ?", HCM, VARIANT);
        cartService.addItem(7L, VARIANT, 1, HCM);
        cartService.addItem(8L, VARIANT, 1, HCM);

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<String>> results = new ArrayList<>();
        for (long user : new long[]{7L, 8L}) {
            results.add(pool.submit(() -> {
                start.await();
                try {
                    orderService.checkout(user, request()).forEach(o -> createdOrders.add(o.getId()));
                    return "OK";
                } catch (BusinessException e) {
                    return "FAIL";
                }
            }));
        }
        start.countDown();
        List<String> outcomes = new ArrayList<>();
        for (Future<String> f : results) {
            outcomes.add(f.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(outcomes).containsExactlyInAnyOrder("OK", "FAIL");
        assertThat(jdbc.queryForObject("select quantity from branch_inventory where branch_id = ? and variant_id = ?",
                Integer.class, HCM, VARIANT)).isZero();
        // người thua vẫn còn giỏ hàng (đơn của họ rollback toàn bộ)
        assertThat(jdbc.queryForObject("select count(*) from cart_items where user_id in (7, 8)", Integer.class)).isEqualTo(1);
    }

    private static CheckoutRequest request() {
        CheckoutRequest r = new CheckoutRequest();
        r.setShipName("Khách");
        r.setShipPhone("0912345678");
        r.setShipAddress("Địa chỉ");
        return r;
    }
}
