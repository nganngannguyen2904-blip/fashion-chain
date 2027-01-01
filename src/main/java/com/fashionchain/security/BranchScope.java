package com.fashionchain.security;

import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import org.springframework.http.HttpStatus;

/** Quy tắc phạm vi chi nhánh: ADMIN toàn chuỗi, quản lý/nhân viên chỉ chi nhánh của mình. */
public final class BranchScope {

    private BranchScope() {
    }

    /** Chi nhánh được xem: ADMIN chọn tùy ý (mặc định defaultBranchId), người khác luôn là chi nhánh của mình. */
    public static Long viewBranch(AppUserDetails actor, Long requested, Long defaultBranchId) {
        if (actor.hasRole(Role.ADMIN)) {
            return requested != null ? requested : defaultBranchId;
        }
        return actor.branchId();
    }

    /** Sửa dữ liệu chi nhánh (tồn kho): ADMIN hoặc quản lý của đúng chi nhánh đó. */
    public static void requireManage(AppUserDetails actor, Long branchId) {
        boolean ok = actor.hasRole(Role.ADMIN)
                || (actor.hasRole(Role.BRANCH_MANAGER) && branchId != null && branchId.equals(actor.branchId()));
        if (!ok) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn không có quyền thao tác trên chi nhánh này");
        }
    }

    public static boolean canManage(AppUserDetails actor, Long branchId) {
        try {
            requireManage(actor, branchId);
            return true;
        } catch (BusinessException e) {
            return false;
        }
    }
}
