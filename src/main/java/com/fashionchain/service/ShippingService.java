package com.fashionchain.service;

import com.fashionchain.entity.enums.DeliveryMethod;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/** Dịch vụ tính phí vận chuyển cấu hình được theo từng đơn chi nhánh và phương thức giao hàng. */
@Service
public class ShippingService {

    private final BigDecimal standardFee;
    private final BigDecimal expressFee;
    private final BigDecimal freeThreshold;

    public ShippingService(@Value("${app.shipping.standard-fee:30000}") BigDecimal standardFee,
                           @Value("${app.shipping.express-fee:50000}") BigDecimal expressFee,
                           @Value("${app.shipping.free-threshold:500000}") BigDecimal freeThreshold) {
        this.standardFee = standardFee;
        this.expressFee = expressFee;
        this.freeThreshold = freeThreshold;
    }

    public BigDecimal calculateFee(BigDecimal orderSubtotal, DeliveryMethod method) {
        DeliveryMethod effective = method == null ? DeliveryMethod.STANDARD : method;
        if (effective == DeliveryMethod.PICKUP) {
            return BigDecimal.ZERO;
        }
        if (effective == DeliveryMethod.EXPRESS) {
            return expressFee;
        }
        if (orderSubtotal != null && orderSubtotal.compareTo(freeThreshold) >= 0) {
            return BigDecimal.ZERO;
        }
        return standardFee;
    }

    public BigDecimal getStandardFee() { return standardFee; }
    public BigDecimal getExpressFee() { return expressFee; }
    public BigDecimal getFreeThreshold() { return freeThreshold; }
}
