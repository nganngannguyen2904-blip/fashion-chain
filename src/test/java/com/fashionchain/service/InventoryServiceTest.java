package com.fashionchain.service;

import com.fashionchain.entity.BranchInventory;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.security.AppUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InventoryServiceTest {

    BranchInventoryRepository repo = mock(BranchInventoryRepository.class);
    InventoryService service = new InventoryService(repo);
    BranchInventory row = new BranchInventory();

    static final AppUserDetails ADMIN = new AppUserDetails(1L, "a", "A", Role.ADMIN, null);
    static final AppUserDetails MANAGER_HN = new AppUserDetails(2L, "m", "M", Role.BRANCH_MANAGER, 1L);
    static final AppUserDetails STAFF_HN = new AppUserDetails(5L, "s", "S", Role.STAFF, 1L);

    @BeforeEach
    void setUp() {
        row.setQuantity(5);
        when(repo.findByVariantIdAndBranchId(10L, 1L)).thenReturn(Optional.of(row));
        when(repo.findByVariantIdAndBranchId(10L, 3L)).thenReturn(Optional.of(row));
    }

    @Test
    void manager_setOwnBranch_ok() {
        service.setQuantity(MANAGER_HN, 1L, 10L, 20);
        assertThat(row.getQuantity()).isEqualTo(20);
    }

    @Test
    void manager_setOtherBranch_forbidden() {
        assertThatThrownBy(() -> service.setQuantity(MANAGER_HN, 3L, 10L, 20))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(row.getQuantity()).isEqualTo(5);
    }

    @Test
    void staff_cannotEditStock() {
        assertThatThrownBy(() -> service.setQuantity(STAFF_HN, 1L, 10L, 20)).isInstanceOf(BusinessException.class);
        assertThat(row.getQuantity()).isEqualTo(5);
    }

    @Test
    void admin_anyBranch_ok() {
        service.setQuantity(ADMIN, 3L, 10L, 0);
        assertThat(row.getQuantity()).isZero();
    }

    @Test
    void negativeQuantity_rejected() {
        assertThatThrownBy(() -> service.setQuantity(ADMIN, 1L, 10L, -1)).isInstanceOf(BusinessException.class);
        assertThat(row.getQuantity()).isEqualTo(5);
    }

    @Test
    void unknownRow_notFound() {
        assertThatThrownBy(() -> service.setQuantity(ADMIN, 1L, 999L, 1))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
