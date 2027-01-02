package com.fashionchain.service;

import com.fashionchain.dto.BranchForm;
import com.fashionchain.entity.BranchInventory;
import com.fashionchain.entity.ProductVariant;
import com.fashionchain.entity.StoreBranch;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.OrderRepository;
import com.fashionchain.repository.ProductVariantRepository;
import com.fashionchain.repository.StoreBranchRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class BranchServiceTest {

    StoreBranchRepository branches = mock(StoreBranchRepository.class);
    OrderRepository orders = mock(OrderRepository.class);
    BranchInventoryRepository inventory = mock(BranchInventoryRepository.class);
    ProductVariantRepository variants = mock(ProductVariantRepository.class);
    BranchService service = new BranchService(branches, orders, inventory, variants);

    private StoreBranch branch(long id) {
        StoreBranch b = new StoreBranch();
        b.setId(id);
        b.setName("CN " + id);
        b.setAddress("addr");
        when(branches.findById(id)).thenReturn(Optional.of(b));
        return b;
    }

    @Test
    void deactivate_branchWithOpenOrders_throws() {
        StoreBranch b = branch(1);
        when(orders.existsByBranchIdAndStatusIn(eq(1L), anyCollection())).thenReturn(true);
        assertThatThrownBy(() -> service.setActive(1L, false)).isInstanceOf(BusinessException.class);
        assertThat(b.isActive()).isTrue();
    }

    @Test
    void deactivate_noOpenOrders_ok() {
        StoreBranch b = branch(2);
        when(orders.existsByBranchIdAndStatusIn(eq(2L), anyCollection())).thenReturn(false);
        service.setActive(2L, false);
        assertThat(b.isActive()).isFalse();
    }

    @Test
    void create_createsZeroInventoryForEveryVariant() {
        ProductVariant v1 = new ProductVariant();
        ProductVariant v2 = new ProductVariant();
        when(variants.findAll()).thenReturn(List.of(v1, v2));
        when(branches.save(any())).thenAnswer(i -> i.getArgument(0));
        BranchForm form = new BranchForm();
        form.setName("Fashion Chain Cần Thơ");
        form.setAddress("1 Hòa Bình");

        StoreBranch created = service.create(form);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<BranchInventory>> rows = ArgumentCaptor.forClass(List.class);
        verify(inventory).saveAll(rows.capture());
        assertThat(rows.getValue()).hasSize(2)
                .allMatch(r -> r.getQuantity() == 0 && r.getBranch() == created);
    }
}
