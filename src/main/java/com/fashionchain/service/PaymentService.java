package com.fashionchain.service;

import com.fashionchain.entity.Order;
import com.fashionchain.entity.Payment;
import com.fashionchain.entity.enums.NotificationType;
import com.fashionchain.entity.enums.PaymentMethod;
import com.fashionchain.entity.enums.PaymentStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.PaymentRepository;
import com.fashionchain.service.payment.PaymentGateway;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyMMdd");

    private final PaymentRepository paymentRepository;
    private final Map<PaymentMethod, PaymentGateway> gateways;
    private final NotificationService notificationService;

    public PaymentService(PaymentRepository paymentRepository, List<PaymentGateway> gatewayList,
                          NotificationService notificationService) {
        this.paymentRepository = paymentRepository;
        this.gateways = gatewayList.stream().collect(Collectors.toMap(PaymentGateway::method, Function.identity()));
        this.notificationService = notificationService;
    }

    public boolean isVnPayLiveConfigured() {
        PaymentGateway gw = gateways.get(PaymentMethod.VNPAY);
        return gw != null && gw.isLiveConfigured();
    }

    @Transactional
    public Payment createForOrder(Order order) {
        Payment p = new Payment();
        p.setOrder(order);
        p.setTransactionRef(newRef(order.getPaymentMethod()));
        p.setProvider(order.getPaymentMethod());
        p.setAmount(order.getGrandTotal());
        p.setStatus(PaymentStatus.PENDING);
        p.setNote(order.getPaymentMethod() == PaymentMethod.COD
                ? "Thanh toán tiền mặt khi nhận hàng"
                : (isVnPayLiveConfigured() ? "Chờ thanh toán VNPay" : "Chế độ Demo VNPay (chưa cấu hình sandbox)"));
        return paymentRepository.save(p);
    }

    /** VNPay không nhận lại mã giao dịch đã dùng, nên mỗi lần trả lại tiền là một giao dịch mới. */
    @Transactional
    public Payment retry(Order order) {
        if (!order.isPayable()) {
            throw new BusinessException("Đơn này không cần thanh toán lại");
        }
        paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId()).stream()
                .filter(p -> p.getStatus() == PaymentStatus.PENDING)
                .forEach(p -> p.setStatus(PaymentStatus.CANCELLED));
        return createForOrder(order);
    }

    @Transactional(readOnly = true)
    public Payment getByRef(String ref) {
        return paymentRepository.findByTransactionRef(ref)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy giao dịch thanh toán"));
    }

    @Transactional(readOnly = true)
    public List<Payment> listByOrder(Long orderId) {
        return paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId);
    }

    public String buildRedirectUrl(Payment payment, String clientIp) {
        PaymentGateway gw = gateways.get(payment.getProvider());
        return gw == null ? null : gw.buildPaymentUrl(payment, clientIp);
    }

    /** Xử lý callback VNPay có kiểm tra chữ ký và chống thanh toán lặp (idempotent). */
    @Transactional
    public Payment handleVnPayCallback(Map<String, String> params) {
        PaymentGateway gw = gateways.get(PaymentMethod.VNPAY);
        PaymentGateway.CallbackResult result = gw.verifyCallback(params);
        if (!result.validSignature()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, result.message());
        }
        Payment payment = getByRef(result.transactionRef());
        if (payment.getStatus() == PaymentStatus.PAID) {
            return payment; // idempotent: không xử lý lặp
        }
        payment.setGatewayTransactionNo(result.gatewayTransactionNo());
        payment.setResponseCode(result.responseCode());
        payment.setNote(result.message());
        if (result.success()) {
            markPaidInternal(payment);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.getOrder().setPaymentStatus(PaymentStatus.FAILED);
        }
        return payment;
    }

    /**
     * Xác nhận mô phỏng thanh toán trong chế độ DEMO (chỉ hoạt động khi chưa cấu hình VNPay sandbox thật).
     */
    @Transactional
    public Payment confirmDemoPayment(Long customerId, String transactionRef, boolean approve) {
        if (isVnPayLiveConfigured()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Chế độ demo bị khóa khi VNPay sandbox/production đã cấu hình");
        }
        Payment payment = getByRef(transactionRef);
        if (!payment.getOrder().getUser().getId().equals(customerId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn không có quyền thao tác giao dịch này");
        }
        if (payment.getStatus() == PaymentStatus.PAID) {
            return payment;
        }
        if (approve) {
            payment.setGatewayTransactionNo("DEMO-" + System.currentTimeMillis());
            payment.setResponseCode("00");
            payment.setNote("Xác nhận thanh toán mô phỏng (Demo Mode)");
            markPaidInternal(payment);
        } else {
            payment.setStatus(PaymentStatus.CANCELLED);
            payment.setResponseCode("24");
            payment.setNote("Khách hủy thanh toán mô phỏng (Demo Mode)");
            payment.getOrder().setPaymentStatus(PaymentStatus.FAILED);
        }
        return payment;
    }

    @Transactional
    public void markOrderCodPaid(Order order) {
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return;
        }
        order.setPaymentStatus(PaymentStatus.PAID);
        paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId()).stream()
                .filter(p -> p.getStatus() == PaymentStatus.PENDING)
                .findFirst()
                .ifPresent(p -> {
                    p.setStatus(PaymentStatus.PAID);
                    p.setPaidAt(LocalDateTime.now());
                    p.setNote("Đã thu tiền COD khi hoàn tất đơn hàng");
                });
    }

    @Transactional
    public void markOrderRefunded(Order order, String reason) {
        order.setPaymentStatus(PaymentStatus.REFUNDED);
        paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId()).stream()
                .filter(p -> p.getStatus() == PaymentStatus.PAID)
                .findFirst()
                .ifPresent(p -> {
                    p.setStatus(PaymentStatus.REFUNDED);
                    p.setNote(reason);
                });
    }

    private void markPaidInternal(Payment payment) {
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(LocalDateTime.now());
        Order order = payment.getOrder();
        order.setPaymentStatus(PaymentStatus.PAID);
        notificationService.notify(order.getUser().getId(),
                "Thanh toán thành công đơn hàng " + order.getCode(),
                "/orders/" + order.getId(), NotificationType.ORDER);
    }

    private String newRef(PaymentMethod method) {
        return (method == PaymentMethod.VNPAY ? "VNP" : "COD")
                + LocalDate.now().format(DATE_FMT)
                + String.format("%06d", RANDOM.nextInt(1_000_000));
    }
}
