package com.fashionchain.dto;

import com.fashionchain.entity.Voucher;
import com.fashionchain.entity.enums.DiscountType;
import com.fashionchain.entity.enums.VoucherScope;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class VoucherForm {
    @NotBlank(message = "Vui lòng nhập mã giảm giá")
    @Size(max = 50, message = "Mã tối đa 50 ký tự")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Mã chỉ gồm chữ, số, dấu gạch ngang hoặc gạch dưới")
    private String code;

    @NotBlank(message = "Vui lòng nhập tên chương trình")
    @Size(max = 150)
    private String name;

    @Size(max = 500)
    private String description;

    @NotNull(message = "Chọn loại giảm giá")
    private DiscountType discountType = DiscountType.PERCENT;

    @NotNull(message = "Nhập giá trị giảm")
    @DecimalMin(value = "1", message = "Giá trị giảm phải lớn hơn 0")
    private BigDecimal discountValue;

    @DecimalMin(value = "0", message = "Giá trị đơn tối thiểu không được âm")
    private BigDecimal minOrderAmount = BigDecimal.ZERO;

    @DecimalMin(value = "0", message = "Mức giảm tối đa không được âm")
    private BigDecimal maxDiscount;

    @NotNull(message = "Chọn ngày bắt đầu")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime startAt = LocalDateTime.now().withSecond(0).withNano(0);

    @NotNull(message = "Chọn ngày kết thúc")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime endAt = LocalDateTime.now().plusMonths(1).withSecond(0).withNano(0);

    @Min(value = 1, message = "Tổng số lượt sử dụng tối thiểu là 1")
    private Integer maxUses;

    @Min(value = 1, message = "Giới hạn mỗi tài khoản tối thiểu là 1")
    private int perUserLimit = 1;

    private VoucherScope scopeType = VoucherScope.ALL;

    private Long scopeId;

    private boolean active = true;

    public static VoucherForm from(Voucher v) {
        VoucherForm f = new VoucherForm();
        f.setCode(v.getCode());
        f.setName(v.getName());
        f.setDescription(v.getDescription());
        f.setDiscountType(v.getDiscountType());
        f.setDiscountValue(v.getDiscountValue());
        f.setMinOrderAmount(v.getMinOrderAmount());
        f.setMaxDiscount(v.getMaxDiscount());
        f.setStartAt(v.getStartAt());
        f.setEndAt(v.getEndAt());
        f.setMaxUses(v.getMaxUses());
        f.setPerUserLimit(v.getPerUserLimit());
        f.setScopeType(v.getScopeType());
        f.setScopeId(v.getScopeId());
        f.setActive(v.isActive());
        return f;
    }
}
