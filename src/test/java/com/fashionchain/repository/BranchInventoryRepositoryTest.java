package com.fashionchain.repository;

import com.fashionchain.entity.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** Chạy trên MySQL thật, mỗi test rollback nên không đụng dữ liệu mẫu. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class BranchInventoryRepositoryTest {

    @Autowired BranchInventoryRepository inventoryRepo;
    @Autowired EntityManager em;

    Long branchId;
    Long variantId;

    @BeforeEach
    void setUp() {
        StoreBranch branch = new StoreBranch();
        branch.setName("Test branch");
        branch.setAddress("Test");
        em.persist(branch);

        Category category = new Category();
        category.setName("Test");
        category.setSlug("test-cat-" + System.nanoTime());
        em.persist(category);

        Product product = new Product();
        product.setCategory(category);
        product.setName("Test product");
        product.setSlug("test-product-" + System.nanoTime());
        product.setPrice(BigDecimal.valueOf(100000));
        ProductVariant variant = new ProductVariant();
        variant.setSku("TEST-" + System.nanoTime());
        variant.setColor("Đen");
        variant.setSize("M");
        product.addVariant(variant);
        em.persist(product);

        BranchInventory inv = new BranchInventory();
        inv.setBranch(branch);
        inv.setVariant(variant);
        inv.setQuantity(3);
        em.persist(inv);
        em.flush();

        branchId = branch.getId();
        variantId = variant.getId();
    }

    private int stock() {
        return inventoryRepo.findByVariantIdAndBranchId(variantId, branchId).orElseThrow().getQuantity();
    }

    @Test
    void decreaseStock_enoughStock_decreases() {
        assertThat(inventoryRepo.decreaseStock(branchId, variantId, 2)).isEqualTo(1);
        assertThat(stock()).isEqualTo(1);
    }

    @Test
    void decreaseStock_exactStock_reachesZero() {
        assertThat(inventoryRepo.decreaseStock(branchId, variantId, 3)).isEqualTo(1);
        assertThat(stock()).isZero();
    }

    @Test
    void decreaseStock_notEnough_changesNothing() {
        assertThat(inventoryRepo.decreaseStock(branchId, variantId, 4)).isZero();
        assertThat(stock()).isEqualTo(3);
    }

    @Test
    void increaseStock_addsBack() {
        assertThat(inventoryRepo.increaseStock(branchId, variantId, 5)).isEqualTo(1);
        assertThat(stock()).isEqualTo(8);
    }
}
