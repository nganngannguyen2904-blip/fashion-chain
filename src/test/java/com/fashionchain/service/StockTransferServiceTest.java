package com.fashionchain.service;

import com.fashionchain.dto.TransferForm;
import com.fashionchain.entity.StockTransfer;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.entity.enums.TransferStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.StockTransferRepository;
import com.fashionchain.security.AppUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class StockTransferServiceTest {

    static final AppUserDetails ADMIN = new AppUserDetails(1L, "admin@fashion.vn", "Admin", Role.ADMIN, null);
    static final AppUserDetails MGR_HN = new AppUserDetails(2L, "manager.hn@fashion.vn", "HN", Role.BRANCH_MANAGER, 1L);
    static final AppUserDetails MGR_HCM = new AppUserDetails(4L, "manager.hcm@fashion.vn", "HCM", Role.BRANCH_MANAGER, 3L);

    @Autowired StockTransferService transferService;
    @Autowired StockTransferRepository transferRepository;
    @Autowired JdbcTemplate jdbc;

    final List<Long> createdTransfers = Collections.synchronizedList(new ArrayList<>());

    @AfterEach
    void cleanup() {
        createdTransfers.forEach(id -> {
            jdbc.update("delete from notifications where link = ?", "/admin/transfers/" + id);
            jdbc.update("delete from inventory_transactions where reference_type = 'TRANSFER' and reference_id = ?", id);
            transferRepository.deleteById(id);
        });
        jdbc.update("update branch_inventory set quantity = 0 where branch_id = 1 and variant_id = 2");
        jdbc.update("update branch_inventory set quantity = 12 where branch_id = 3 and variant_id = 2");
        createdTransfers.clear();
    }

    private int stock(long branchId, long variantId) {
        return jdbc.queryForObject("select quantity from branch_inventory where branch_id = ? and variant_id = ?",
                Integer.class, branchId, variantId);
    }

    @Test
    void fullWorkflow_andConcurrentReceive_neverDoubleAddsStock() throws Exception {
        jdbc.update("update branch_inventory set quantity = 10 where branch_id = 3 and variant_id = 2");
        jdbc.update("update branch_inventory set quantity = 2 where branch_id = 1 and variant_id = 2");

        TransferForm f = new TransferForm();
        f.setSourceBranchId(3L);
        f.setTargetBranchId(1L);
        f.setVariantId(2L);
        f.setQuantity(4);
        f.setNote("Chuyển bổ sung HN");
        f.setDraft(true);

        StockTransfer tf = transferService.create(MGR_HCM, f);
        createdTransfers.add(tf.getId());
        assertThat(tf.getStatus()).isEqualTo(TransferStatus.DRAFT);

        transferService.submit(MGR_HCM, tf.getId());
        // Quản lý không được tự duyệt
        assertThatThrownBy(() -> transferService.approve(MGR_HCM, tf.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);

        transferService.approve(ADMIN, tf.getId());
        transferService.dispatch(MGR_HCM, tf.getId());
        assertThat(stock(3L, 2L)).isEqualTo(6);
        assertThat(stock(1L, 2L)).isEqualTo(2);

        // Hai request cùng xác nhận nhận hàng đồng thời -> chỉ 1 thành công, kho đích chỉ cộng ĐÚNG 1 lần (2 + 4 = 6)
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<String>> futures = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    transferService.receive(MGR_HN, tf.getId(), Map.of(), null);
                    return "OK";
                } catch (BusinessException e) {
                    return "FAIL";
                }
            }));
        }
        start.countDown();
        List<String> outcomes = new ArrayList<>();
        for (Future<String> fut : futures) {
            outcomes.add(fut.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(outcomes).containsExactlyInAnyOrder("OK", "FAIL");
        assertThat(stock(1L, 2L)).isEqualTo(6);
        assertThat(transferRepository.findById(tf.getId()).orElseThrow().getStatus()).isEqualTo(TransferStatus.RECEIVED);
    }
}
