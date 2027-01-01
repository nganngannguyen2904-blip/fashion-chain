package com.fashionchain.service.payment;

import com.fashionchain.entity.Payment;
import com.fashionchain.entity.enums.PaymentMethod;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Adapter thanh toán VNPay (HMAC-SHA512).
 * - Khi có cấu hình VNPAY_TMN_CODE & VNPAY_HASH_SECRET: tạo URL chuyển hướng sandbox/production thật và xác minh chữ ký.
 * - Khi chưa cấu hình: đánh dấu rõ isLiveConfigured() = false và sử dụng luồng kiểm thử demo cục bộ có ký HMAC nội bộ.
 */
@Component
public class VnPayPaymentGateway implements PaymentGateway {

    private static final DateTimeFormatter VNP_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final String tmnCode;
    private final String hashSecret;
    private final String payUrl;
    private final String returnUrl;

    public VnPayPaymentGateway(@Value("${app.payment.vnpay.tmn-code:}") String tmnCode,
                               @Value("${app.payment.vnpay.hash-secret:}") String hashSecret,
                               @Value("${app.payment.vnpay.pay-url:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}") String payUrl,
                               @Value("${app.payment.vnpay.return-url:http://localhost:8080/payments/vnpay/return}") String returnUrl) {
        this.tmnCode = tmnCode;
        this.hashSecret = hashSecret;
        this.payUrl = payUrl;
        this.returnUrl = returnUrl;
    }

    @Override
    public PaymentMethod method() {
        return PaymentMethod.VNPAY;
    }

    @Override
    public boolean isLiveConfigured() {
        return StringUtils.hasText(tmnCode) && StringUtils.hasText(hashSecret)
                && !tmnCode.startsWith("YOUR_") && !hashSecret.startsWith("YOUR_");
    }

    @Override
    public String buildPaymentUrl(Payment payment, String clientIp) {
        if (!isLiveConfigured()) {
            return "/payments/demo/" + payment.getTransactionRef();
        }
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", tmnCode);
        params.put("vnp_Amount", payment.getAmount().multiply(BigDecimal.valueOf(100)).toPlainString());
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", payment.getTransactionRef());
        params.put("vnp_OrderInfo", "Thanh toan don hang " + payment.getOrder().getCode());
        params.put("vnp_OrderType", "fashion");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", returnUrl);
        params.put("vnp_IpAddr", StringUtils.hasText(clientIp) ? clientIp : "127.0.0.1");
        LocalDateTime now = LocalDateTime.now();
        params.put("vnp_CreateDate", now.format(VNP_TIME));
        params.put("vnp_ExpireDate", now.plusMinutes(15).format(VNP_TIME));

        String query = buildQuery(params);
        String secureHash = hmacSha512(hashSecret, query);
        return payUrl + "?" + query + "&vnp_SecureHash=" + secureHash;
    }

    @Override
    public CallbackResult verifyCallback(Map<String, String> rawParams) {
        String receivedHash = rawParams.get("vnp_SecureHash");
        String txnRef = rawParams.get("vnp_TxnRef");
        String responseCode = rawParams.get("vnp_ResponseCode");
        String transactionNo = rawParams.get("vnp_TransactionNo");

        if (!isLiveConfigured()) {
            return new CallbackResult(false, false, txnRef, transactionNo, "NOT_CONFIGURED",
                    "VNPay sandbox chưa được cấu hình (VNPAY_TMN_CODE / VNPAY_HASH_SECRET)");
        }
        if (!StringUtils.hasText(receivedHash) || !StringUtils.hasText(txnRef)) {
            return new CallbackResult(false, false, txnRef, transactionNo, "INVALID", "Thiếu chữ ký hoặc mã giao dịch");
        }
        Map<String, String> sorted = new TreeMap<>();
        rawParams.forEach((k, v) -> {
            if (k.startsWith("vnp_") && !"vnp_SecureHash".equals(k) && !"vnp_SecureHashType".equals(k)
                    && StringUtils.hasText(v)) {
                sorted.put(k, v);
            }
        });
        String expected = hmacSha512(hashSecret, buildQuery(sorted));
        boolean valid = MessageDigest.isEqual(
                expected.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8),
                receivedHash.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            return new CallbackResult(false, false, txnRef, transactionNo, "BAD_SIGNATURE", "Chữ ký VNPay không hợp lệ");
        }
        boolean ok = "00".equals(responseCode);
        return new CallbackResult(true, ok, txnRef, transactionNo, responseCode,
                ok ? "Thanh toán VNPay thành công" : "Thanh toán VNPay thất bại (mã " + responseCode + ")");
    }

    public static String hmacSha512(String key, String data) {
        try {
            Mac hmac = Mac.getInstance("HmacSHA512");
            hmac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] bytes = hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (Exception e) {
            throw new IllegalStateException("Không thể ký HMAC-SHA512", e);
        }
    }

    private static String buildQuery(Map<String, String> sortedParams) {
        StringBuilder sb = new StringBuilder();
        sortedParams.forEach((k, v) -> {
            if (sb.length() > 0) sb.append('&');
            sb.append(URLEncoder.encode(k, StandardCharsets.US_ASCII))
              .append('=')
              .append(URLEncoder.encode(v, StandardCharsets.US_ASCII));
        });
        return sb.toString();
    }
}
