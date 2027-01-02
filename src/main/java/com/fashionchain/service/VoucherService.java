package com.fashionchain.service;

import com.fashionchain.dto.VoucherForm;
import com.fashionchain.dto.VoucherPreview;
import com.fashionchain.entity.CartItem;
import com.fashionchain.entity.Order;
import com.fashionchain.entity.Voucher;
import com.fashionchain.entity.VoucherUsage;
import com.fashionchain.entity.enums.DiscountType;
import com.fashionchain.entity.enums.VoucherScope;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.repository.VoucherRepository;
import com.fashionchain.repository.VoucherUsageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class VoucherService {

    private final VoucherRepository voucherRepository;
    private final VoucherUsageRepository usageRepository;
    private final UserRepository userRepository;

    public VoucherService(VoucherRepository voucherRepository, VoucherUsageRepository usageRepository,
                          UserRepository userRepository) {
        this.voucherRepository = voucherRepository;
        this.usageRepository = usageRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<Voucher> adminSearch(String keyword, Boolean active, Pageable pageable) {
        return voucherRepository.adminSearch(StringUtils.hasText(keyword) ? keyword.trim() : null, active, pageable);
    }

    @Transactional(readOnly = true)
    public List<Voucher> listAvailable() {
        return voucherRepository.findAvailable(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public Voucher get(Long id) {
        return voucherRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy mã giảm giá"));
    }

    @Transactional
    public Voucher create(VoucherForm form) {
        String code = normalize(form.getCode());
        if (voucherRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException("Mã giảm giá \"" + code + "\" đã tồn tại");
        }
        validateForm(form);
        Voucher v = new Voucher();
        apply(v, form, code);
        return voucherRepository.save(v);
    }

    @Transactional
    public void update(Long id, VoucherForm form) {
        Voucher v = get(id);
        String code = normalize(form.getCode());
        if (!v.getCode().equalsIgnoreCase(code) && voucherRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException("Mã giảm giá \"" + code + "\" đã tồn tại");
        }
        validateForm(form);
        apply(v, form, code);
    }

    @Transactional
    public void setActive(Long id, boolean active) {
        get(id).setActive(active);
    }

    @Transactional
    public void delete(Long id) {
        Voucher v = get(id);
        if (v.getUsedCount() > 0) {
            v.setActive(false);
            throw new BusinessException("Mã đã có lượt sử dụng, đã tự động chuyển sang ngừng kích hoạt thay vì xóa");
        }
        voucherRepository.delete(v);
    }

    /** Xem trước mức giảm trên giỏ hàng (không tăng lượt dùng). */
    @Transactional(readOnly = true)
    public VoucherPreview preview(Long userId, String code, List<CartItem> cart, BigDecimal shippingTotal) {
        if (!StringUtils.hasText(code)) {
            return VoucherPreview.error("Vui lòng nhập mã giảm giá");
        }
        try {
            Voucher v = validateEligibility(userId, code, cart);
            BigDecimal eligible = eligibleSubtotal(v, cart);
            BigDecimal shipping = shippingTotal == null ? BigDecimal.ZERO : shippingTotal;
            BigDecimal discount = v.getDiscountType() == DiscountType.FREESHIP
                    ? v.calculateShippingDiscount(shipping)
                    : v.calculateDiscount(eligible);
            if (v.getDiscountType() == DiscountType.FREESHIP && shipping.compareTo(BigDecimal.ZERO) == 0) {
                return VoucherPreview.error("Đơn hàng của bạn đã được miễn phí vận chuyển nên không cần dùng mã này");
            }
            BigDecimal subtotal = totalCartAmount(cart);
            BigDecimal finalTotal = subtotal.add(shipping).subtract(discount).max(BigDecimal.ZERO);
            String label = v.getDiscountType() == DiscountType.FREESHIP
                    ? "Áp dụng thành công mã miễn phí vận chuyển " + v.getCode() + " (-" + discount.toPlainString() + " ₫)"
                    : "Áp dụng thành công mã " + v.getCode() + " (-" + discount.toPlainString() + " ₫)";
            return new VoucherPreview(true, v.getCode(), label, discount, finalTotal);
        } catch (BusinessException e) {
            return VoucherPreview.error(e.getMessage());
        }
    }

    /**
     * Xác thực và khóa lượt dùng nguyên tử khi checkout.
     * Chống vượt giới hạn maxUses khi nhiều người thanh toán đồng thời.
     */
    @Transactional
    public ClaimedVoucher claimForCheckout(Long userId, String code, List<CartItem> cart) {
        return claimForCheckout(userId, code, cart, BigDecimal.ZERO);
    }

    @Transactional
    public ClaimedVoucher claimForCheckout(Long userId, String code, List<CartItem> cart, BigDecimal shippingTotal) {
        Voucher v = validateEligibility(userId, code, cart);
        BigDecimal eligible = eligibleSubtotal(v, cart);
        BigDecimal shipping = shippingTotal == null ? BigDecimal.ZERO : shippingTotal;
        BigDecimal discount = v.getDiscountType() == DiscountType.FREESHIP
                ? v.calculateShippingDiscount(shipping)
                : v.calculateDiscount(eligible);
        if (discount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(v.getDiscountType() == DiscountType.FREESHIP
                    ? "Đơn hàng của bạn đã được miễn phí vận chuyển nên không cần dùng mã này"
                    : "Mã giảm giá không áp dụng cho các sản phẩm trong giỏ");
        }
        int updated = voucherRepository.incrementUsedCountIfAvailable(v.getId());
        if (updated == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "Mã giảm giá " + v.getCode() + " đã hết lượt sử dụng");
        }
        return new ClaimedVoucher(v.getId(), v.getCode(), discount);
    }

    @Transactional
    public void recordUsage(Long voucherId, Long userId, Order order, BigDecimal discountAmount) {
        VoucherUsage usage = new VoucherUsage();
        usage.setVoucher(voucherRepository.getReferenceById(voucherId));
        usage.setUser(userRepository.getReferenceById(userId));
        usage.setOrder(order);
        usage.setDiscountAmount(discountAmount);
        usageRepository.save(usage);
    }

    private Voucher validateEligibility(Long userId, String rawCode, List<CartItem> cart) {
        String code = normalize(rawCode);
        Voucher v = voucherRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new BusinessException("Mã giảm giá không tồn tại"));
        LocalDateTime now = LocalDateTime.now();
        if (!v.isActive()) {
            throw new BusinessException("Mã giảm giá hiện không hoạt động");
        }
        if (now.isBefore(v.getStartAt())) {
            throw new BusinessException("Mã giảm giá chưa đến thời gian áp dụng");
        }
        if (now.isAfter(v.getEndAt())) {
            throw new BusinessException("Mã giảm giá đã hết hạn");
        }
        if (v.getMaxUses() != null && v.getUsedCount() >= v.getMaxUses()) {
            throw new BusinessException(HttpStatus.CONFLICT, "Mã giảm giá đã hết lượt sử dụng");
        }
        long userUsed = usageRepository.countByVoucherIdAndUserId(v.getId(), userId);
        if (userUsed >= v.getPerUserLimit()) {
            throw new BusinessException("Bạn đã sử dụng hết lượt của mã giảm giá này");
        }
        BigDecimal eligible = eligibleSubtotal(v, cart);
        if (eligible.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Không có sản phẩm nào trong giỏ thuộc phạm vi áp dụng của mã này");
        }
        if (eligible.compareTo(v.getMinOrderAmount()) < 0) {
            throw new BusinessException("Đơn hàng cần tối thiểu " + v.getMinOrderAmount().toPlainString() + " ₫ để dùng mã này");
        }
        return v;
    }

    private static BigDecimal totalCartAmount(List<CartItem> cart) {
        return cart.stream()
                .map(c -> c.getVariant().getProduct().getPrice().multiply(BigDecimal.valueOf(c.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal eligibleSubtotal(Voucher v, List<CartItem> cart) {
        return cart.stream()
                .filter(c -> matchesScope(v, c))
                .map(c -> c.getVariant().getProduct().getPrice().multiply(BigDecimal.valueOf(c.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static boolean matchesScope(Voucher v, CartItem item) {
        if (v.getScopeType() == VoucherScope.ALL || v.getScopeId() == null) {
            return true;
        }
        if (v.getScopeType() == VoucherScope.CATEGORY) {
            return item.getVariant().getProduct().getCategory().getId().equals(v.getScopeId());
        }
        if (v.getScopeType() == VoucherScope.PRODUCT) {
            return item.getVariant().getProduct().getId().equals(v.getScopeId());
        }
        if (v.getScopeType() == VoucherScope.BRANCH) {
            return item.getBranch() != null && item.getBranch().getId().equals(v.getScopeId());
        }
        return false;
    }

    private static void validateForm(VoucherForm form) {
        if (form.getDiscountType() == DiscountType.PERCENT && form.getDiscountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BusinessException("Mức giảm phần trăm không được vượt quá 100%");
        }
        if (form.getEndAt().isBefore(form.getStartAt())) {
            throw new BusinessException("Ngày kết thúc phải sau ngày bắt đầu");
        }
        if (form.getScopeType() != VoucherScope.ALL && form.getScopeId() == null) {
            throw new BusinessException("Vui lòng chọn danh mục hoặc sản phẩm áp dụng");
        }
    }

    private static void apply(Voucher v, VoucherForm form, String code) {
        v.setCode(code);
        v.setName(form.getName().trim());
        v.setDescription(StringUtils.hasText(form.getDescription()) ? form.getDescription().trim() : null);
        v.setDiscountType(form.getDiscountType());
        v.setDiscountValue(form.getDiscountValue());
        v.setMinOrderAmount(form.getMinOrderAmount() == null ? BigDecimal.ZERO : form.getMinOrderAmount());
        v.setMaxDiscount(form.getMaxDiscount());
        v.setStartAt(form.getStartAt());
        v.setEndAt(form.getEndAt());
        v.setMaxUses(form.getMaxUses());
        v.setPerUserLimit(form.getPerUserLimit());
        v.setScopeType(form.getScopeType() == null ? VoucherScope.ALL : form.getScopeType());
        v.setScopeId(v.getScopeType() == VoucherScope.ALL ? null : form.getScopeId());
        v.setActive(form.isActive());
    }

    private static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    public record ClaimedVoucher(Long voucherId, String code, BigDecimal discountAmount) {}
}
