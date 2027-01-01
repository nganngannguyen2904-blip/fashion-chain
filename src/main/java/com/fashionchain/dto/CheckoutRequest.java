package com.fashionchain.dto;

import com.fashionchain.entity.enums.DeliveryMethod;
import com.fashionchain.entity.enums.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CheckoutRequest {
    @NotBlank(message = "Vui lòng nhập tên người nhận")
    @Size(max = 100, message = "Tối đa 100 ký tự")
    private String shipName;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^0\\d{9,10}$", message = "Số điện thoại gồm 10-11 chữ số, bắt đầu bằng 0")
    private String shipPhone;

    private String shipAddress;

    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
    private String note;

    @Size(max = 50, message = "Mã giảm giá tối đa 50 ký tự")
    private String voucherCode;

    private DeliveryMethod deliveryMethod = DeliveryMethod.STANDARD;

    private PaymentMethod paymentMethod = PaymentMethod.COD;

    private Long addressId;

    // NẾP Gift Mode
    private boolean gift = false;

    @Size(max = 120, message = "Tên người nhận quà tối đa 120 ký tự")
    private String giftRecipientName;

    @Size(max = 20, message = "Số điện thoại người nhận quà tối đa 20 ký tự")
    private String giftRecipientPhone;

    @Size(max = 500, message = "Lời chúc tối đa 500 ký tự")
    private String giftMessage;

    private boolean giftWrap = false;

    private boolean hidePriceOnSlip = false;

    /**
     * Ràng buộc đặt trên getter để kiểm tra cả trường hợp Nhận tại cửa hàng: khách không cần nhập địa chỉ,
     * OrderService sẽ ghi địa chỉ chi nhánh. Lỗi vẫn gắn vào trường "shipAddress" nên form hiển thị đúng chỗ.
     */
    @NotBlank(message = "Vui lòng nhập địa chỉ giao hàng")
    @Size(max = 255, message = "Tối đa 255 ký tự")
    public String getShipAddress() {
        if (deliveryMethod == DeliveryMethod.PICKUP && (shipAddress == null || shipAddress.isBlank())) {
            return "Nhận tại cửa hàng";
        }
        return shipAddress;
    }
}
