package com.fashionchain.dto;

import com.fashionchain.entity.UserAddress;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AddressForm {
    @NotBlank(message = "Vui lòng nhập tên người nhận")
    @Size(max = 100)
    private String recipientName;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^0\\d{9,10}$", message = "Số điện thoại gồm 10-11 chữ số, bắt đầu bằng 0")
    private String phone;

    @NotBlank(message = "Vui lòng nhập địa chỉ chi tiết")
    @Size(max = 255)
    private String addressLine;

    @Size(max = 100)
    private String ward;

    @Size(max = 100)
    private String district;

    @Size(max = 100)
    private String city;

    private boolean defaultAddress = false;

    public static AddressForm from(UserAddress a) {
        AddressForm f = new AddressForm();
        f.setRecipientName(a.getRecipientName());
        f.setPhone(a.getPhone());
        f.setAddressLine(a.getAddressLine());
        f.setWard(a.getWard());
        f.setDistrict(a.getDistrict());
        f.setCity(a.getCity());
        f.setDefaultAddress(a.isDefaultAddress());
        return f;
    }
}
