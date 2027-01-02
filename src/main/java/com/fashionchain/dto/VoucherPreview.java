package com.fashionchain.dto;

import java.math.BigDecimal;

public record VoucherPreview(boolean valid, String code, String message, BigDecimal discountAmount, BigDecimal finalTotal) {
    public static VoucherPreview error(String message) {
        return new VoucherPreview(false, null, message, BigDecimal.ZERO, BigDecimal.ZERO);
    }
}
