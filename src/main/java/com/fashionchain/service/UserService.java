package com.fashionchain.service;

import com.fashionchain.dto.PasswordChangeForm;
import com.fashionchain.dto.ProfileUpdateForm;
import com.fashionchain.dto.UploadedImage;
import com.fashionchain.dto.UserForm;
import com.fashionchain.entity.StoreBranch;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.OrderRepository;
import com.fashionchain.repository.RefreshTokenRepository;
import com.fashionchain.repository.StoreBranchRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AppUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final ImageService imageService;
    private final StoreBranchRepository branchRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenRepository refreshTokenRepository;
    private final OrderRepository orderRepository;

    @Autowired
    public UserService(UserRepository userRepository, ImageService imageService,
                       StoreBranchRepository branchRepository, PasswordEncoder passwordEncoder,
                       RefreshTokenRepository refreshTokenRepository, OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.imageService = imageService;
        this.branchRepository = branchRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenRepository = refreshTokenRepository;
        this.orderRepository = orderRepository;
    }

    /** Constructor rút gọn cho unit test cũ. */
    public UserService(UserRepository userRepository, ImageService imageService) {
        this(userRepository, imageService, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public User get(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
    }

    @Transactional
    public void updateAvatar(Long userId, MultipartFile file) {
        User user = get(userId);
        UploadedImage uploaded = imageService.upload(file, "avatars");
        String oldPublicId = user.getAvatarPublicId();
        user.setAvatarUrl(uploaded.url());
        user.setAvatarPublicId(uploaded.publicId());
        imageService.delete(oldPublicId);
    }

    @Transactional
    public void updateProfile(Long userId, ProfileUpdateForm form) {
        User user = get(userId);
        user.setFullName(form.getFullName().trim());
        user.setPhone(StringUtils.hasText(form.getPhone()) ? form.getPhone().trim() : null);
    }

    @Transactional
    public void changePassword(Long userId, PasswordChangeForm form) {
        User user = get(userId);
        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Mật khẩu hiện tại không đúng");
        }
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new BusinessException("Xác nhận mật khẩu mới không khớp");
        }
        user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
        refreshTokenRepository.revokeAllByUserId(userId);
    }

    @Transactional(readOnly = true)
    public Page<User> searchUsers(AppUserDetails actor, Role role, Long branchId, String keyword, Pageable pageable) {
        String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
        if (actor.hasRole(Role.ADMIN)) {
            return userRepository.adminSearch(role, null, branchId, kw, pageable);
        }
        if (actor.hasRole(Role.BRANCH_MANAGER)) {
            // Quản lý chi nhánh chỉ được xem nhân viên thuộc chi nhánh của mình.
            return userRepository.adminSearch(Role.STAFF, List.of(Role.STAFF), actor.branchId(), kw, pageable);
        }
        throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn không có quyền quản lý người dùng");
    }

    @Transactional(readOnly = true)
    public Page<User> searchCustomers(String keyword, Pageable pageable) {
        String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return userRepository.adminSearch(Role.CUSTOMER, null, null, kw, pageable);
    }

    @Transactional(readOnly = true)
    public Map<Long, CustomerSummary> customerSummaries(Collection<User> customers) {
        List<Long> ids = customers.stream().map(User::getId).toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, CustomerSummary> map = new HashMap<>();
        for (Object[] row : orderRepository.customerStats(ids)) {
            Long uid = (Long) row[0];
            long count = ((Number) row[1]).longValue();
            BigDecimal spent = row[2] == null ? BigDecimal.ZERO : new BigDecimal(row[2].toString());
            map.put(uid, new CustomerSummary(count, spent));
        }
        return map;
    }

    @Transactional
    public User createByAdmin(AppUserDetails actor, UserForm form) {
        enforceHierarchy(actor, form.getRole(), form.getBranchId());
        if (!StringUtils.hasText(form.getPassword()) || form.getPassword().length() < 6) {
            throw new BusinessException("Mật khẩu phải từ 6 ký tự trở lên");
        }
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("Email đã tồn tại trong hệ thống");
        }
        User user = new User();
        user.setEmail(email);
        user.setFullName(form.getFullName().trim());
        user.setPhone(StringUtils.hasText(form.getPhone()) ? form.getPhone().trim() : null);
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setRole(actor.hasRole(Role.BRANCH_MANAGER) ? Role.STAFF : form.getRole());
        user.setEnabled(form.isEnabled());
        user.setBranch(resolveBranch(actor, user.getRole(), form.getBranchId()));
        return userRepository.save(user);
    }

    @Transactional
    public void updateByAdmin(AppUserDetails actor, Long targetId, UserForm form) {
        User target = get(targetId);
        enforceTargetManageable(actor, target);
        Role effectiveRole = actor.hasRole(Role.BRANCH_MANAGER) ? Role.STAFF : form.getRole();
        enforceHierarchy(actor, effectiveRole, form.getBranchId());

        if (target.getId().equals(actor.id()) && (!form.isEnabled() || effectiveRole != target.getRole())) {
            throw new BusinessException("Không thể tự khóa tài khoản hoặc tự hạ quyền của chính mình");
        }
        target.setFullName(form.getFullName().trim());
        target.setPhone(StringUtils.hasText(form.getPhone()) ? form.getPhone().trim() : null);
        target.setRole(effectiveRole);
        target.setBranch(resolveBranch(actor, effectiveRole, form.getBranchId()));
        if (StringUtils.hasText(form.getPassword())) {
            if (form.getPassword().length() < 6) {
                throw new BusinessException("Mật khẩu mới phải từ 6 ký tự trở lên");
            }
            target.setPasswordHash(passwordEncoder.encode(form.getPassword()));
            refreshTokenRepository.revokeAllByUserId(targetId);
        }
        boolean wasEnabled = target.isEnabled();
        target.setEnabled(form.isEnabled());
        if (wasEnabled && !form.isEnabled()) {
            refreshTokenRepository.revokeAllByUserId(targetId);
        }
    }

    @Transactional
    public void setEnabled(AppUserDetails actor, Long targetId, boolean enabled) {
        User target = get(targetId);
        enforceTargetManageable(actor, target);
        if (target.getId().equals(actor.id()) && !enabled) {
            throw new BusinessException("Không thể tự khóa tài khoản của chính mình");
        }
        target.setEnabled(enabled);
        if (!enabled) {
            refreshTokenRepository.revokeAllByUserId(targetId);
        }
    }

    private void enforceHierarchy(AppUserDetails actor, Role targetRole, Long targetBranchId) {
        if (actor.hasRole(Role.ADMIN)) {
            return;
        }
        if (actor.hasRole(Role.BRANCH_MANAGER)) {
            if (targetRole != Role.STAFF) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Quản lý chi nhánh chỉ được tạo/chỉnh sửa tài khoản STAFF");
            }
            if (targetBranchId != null && !targetBranchId.equals(actor.branchId())) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Không thể phân công nhân viên sang chi nhánh khác");
            }
            return;
        }
        throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn không có quyền quản lý tài khoản");
    }

    private void enforceTargetManageable(AppUserDetails actor, User target) {
        if (actor.hasRole(Role.ADMIN)) {
            return;
        }
        if (actor.hasRole(Role.BRANCH_MANAGER)) {
            boolean ownBranchStaff = target.getRole() == Role.STAFF
                    && target.getBranch() != null
                    && target.getBranch().getId().equals(actor.branchId());
            if (!ownBranchStaff) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn chỉ được thao tác nhân viên trong chi nhánh của mình");
            }
            return;
        }
        throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn không có quyền quản lý tài khoản");
    }

    private StoreBranch resolveBranch(AppUserDetails actor, Role role, Long requestedBranchId) {
        if (role == Role.ADMIN || role == Role.CUSTOMER) {
            return null;
        }
        Long branchId = actor.hasRole(Role.BRANCH_MANAGER) ? actor.branchId() : requestedBranchId;
        if (branchId == null) {
            throw new BusinessException("Nhân viên / Quản lý chi nhánh bắt buộc phải gắn với một chi nhánh");
        }
        return branchRepository.findById(branchId)
                .orElseThrow(() -> new BusinessException("Chi nhánh không tồn tại"));
    }

    public record CustomerSummary(long orderCount, BigDecimal totalSpent) {
        public static final CustomerSummary EMPTY = new CustomerSummary(0, BigDecimal.ZERO);
    }
}
