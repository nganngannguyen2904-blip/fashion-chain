package com.fashionchain.security;

import com.fashionchain.entity.enums.Role;
import org.springframework.security.core.Authentication;

import java.security.Principal;

/**
 * Người dùng đang đăng nhập, dựng từ claims của JWT (không truy vấn DB mỗi request).
 * Hỗ trợ phân quyền 3 cấp: ADMIN (toàn chuỗi), REGION_MANAGER (theo regionId), BRANCH_MANAGER/STAFF (theo branchId).
 */
public record AppUserDetails(Long id, String email, String fullName, Role role, Long branchId, Long regionId) implements Principal {

    /** Constructor tương thích ngược 5 tham số cho các unit test hiện có. */
    public AppUserDetails(Long id, String email, String fullName, Role role, Long branchId) {
        this(id, email, fullName, role, branchId, null);
    }

    public boolean hasRole(Role r) {
        return role == r;
    }

    @Override
    public String getName() {
        return email;
    }

    /** Lấy người dùng từ Principal của phiên WebSocket (là Authentication lúc handshake); null nếu không có. */
    public static AppUserDetails from(Principal principal) {
        return principal instanceof Authentication a && a.getPrincipal() instanceof AppUserDetails u ? u : null;
    }
}
