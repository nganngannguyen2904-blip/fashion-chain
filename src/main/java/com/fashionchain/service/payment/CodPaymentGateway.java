package com.fashionchain.service.payment;

import com.fashionchain.entity.Payment;
import com.fashionchain.entity.enums.PaymentMethod;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class CodPaymentGateway implements PaymentGateway {

    @Override
    public PaymentMethod method() {
        return PaymentMethod.COD;
    }

    @Override
    public boolean isLiveConfigured() {
        return true;
    }

    @Override
    public String buildPaymentUrl(Payment payment, String clientIp) {
        return null;
    }

    @Override
    public CallbackResult verifyCallback(Map<String, String> params) {
        return new CallbackResult(false, false, null, null, "UNSUPPORTED", "COD không sử dụng callback trực tuyến");
    }
}
