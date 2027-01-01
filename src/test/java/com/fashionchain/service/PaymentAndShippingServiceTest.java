package com.fashionchain.service;

import com.fashionchain.entity.Order;
import com.fashionchain.entity.Payment;
import com.fashionchain.entity.enums.DeliveryMethod;
import com.fashionchain.entity.enums.PaymentMethod;
import com.fashionchain.entity.enums.PaymentStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.OrderRepository;
import com.fashionchain.service.payment.VnPayPaymentGateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class PaymentAndShippingServiceTest {

    @Autowired ShippingService shippingService;
    @Autowired PaymentService paymentService;
    @Autowired OrderRepository orderRepository;

    @Test
    void shippingService_calculatesStandardExpressPickup() {
        assertThat(shippingService.calculateFee(new BigDecimal("200000"), DeliveryMethod.STANDARD)).isEqualByComparingTo("30000");
        assertThat(shippingService.calculateFee(new BigDecimal("500000"), DeliveryMethod.STANDARD)).isEqualByComparingTo("0");
        assertThat(shippingService.calculateFee(new BigDecimal("800000"), DeliveryMethod.EXPRESS)).isEqualByComparingTo("50000");
        assertThat(shippingService.calculateFee(new BigDecimal("100000"), DeliveryMethod.PICKUP)).isEqualByComparingTo("0");
    }

    @Test
    void vnpayGateway_verifiesValidSignature_andRejectsTamperedCallback() {
        VnPayPaymentGateway gw = new VnPayPaymentGateway("DEMO_TMN", "SUPER_SECRET_KEY_1234567890",
                "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html", "http://localhost:8080/payments/vnpay/return");
        assertThat(gw.isLiveConfigured()).isTrue();

        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Amount", "50000000");
        params.put("vnp_ResponseCode", "00");
        params.put("vnp_TransactionNo", "14567890");
        params.put("vnp_TxnRef", "VNP261220000001");
        String query = "vnp_Amount=50000000&vnp_ResponseCode=00&vnp_TransactionNo=14567890&vnp_TxnRef=VNP261220000001";
        params.put("vnp_SecureHash", VnPayPaymentGateway.hmacSha512("SUPER_SECRET_KEY_1234567890", query));

        var ok = gw.verifyCallback(params);
        assertThat(ok.validSignature()).isTrue();
        assertThat(ok.success()).isTrue();

        // Giả mạo số tiền -> chữ ký sai
        params.put("vnp_Amount", "100");
        var forged = gw.verifyCallback(params);
        assertThat(forged.validSignature()).isFalse();
    }

    @Test
    void demoPayment_confirmMarksPaid_andBlocksOtherCustomer() {
        Order order = orderRepository.findById(9L).orElseThrow(); // belongs to customer1 (user 7)
        order.setPaymentMethod(PaymentMethod.VNPAY);
        Payment p = paymentService.createForOrder(order);

        assertThatThrownBy(() -> paymentService.confirmDemoPayment(8L, p.getTransactionRef(), true))
                .isInstanceOf(BusinessException.class);

        Payment confirmed = paymentService.confirmDemoPayment(7L, p.getTransactionRef(), true);
        assertThat(confirmed.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
    }
}
