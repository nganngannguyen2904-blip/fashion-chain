package com.fashionchain.service.payment;

import com.fashionchain.entity.Payment;
import com.fashionchain.entity.enums.PaymentMethod;

import java.util.Map;

/** Interface mở rộng cho các cổng thanh toán (COD, VNPay, MoMo, ZaloPay...). */
public interface PaymentGateway {

    PaymentMethod method();

    /** true nếu đã cấu hình đủ credential sandbox/production; false nếu chạy chế độ demo. */
    boolean isLiveConfigured();

    /** Tạo URL chuyển hướng tới cổng thanh toán (hoặc null với COD / trang mô phỏng demo). */
    String buildPaymentUrl(Payment payment, String clientIp);

    /** Xác minh chữ ký và phản hồi callback từ cổng thanh toán. */
    CallbackResult verifyCallback(Map<String, String> params);

    record CallbackResult(boolean validSignature, boolean success, String transactionRef,
                          String gatewayTransactionNo, String responseCode, String message) {}
}
