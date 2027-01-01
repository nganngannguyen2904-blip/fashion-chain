package com.fashionchain.controller.api;

import com.fashionchain.dto.AddressForm;
import com.fashionchain.entity.UserAddress;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.AddressService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** API thêm nhanh địa chỉ giao hàng ngay tại trang Checkout (chỉ CUSTOMER, chỉ thao tác trên tài khoản của chính mình). */
@RestController
@RequestMapping("/api/addresses")
public class AddressApiController {

    private final AddressService addressService;

    public AddressApiController(AddressService addressService) {
        this.addressService = addressService;
    }

    @PostMapping
    public Map<String, Object> create(@AuthenticationPrincipal AppUserDetails me,
                                      @Valid @RequestBody AddressForm form,
                                      BindingResult binding) {
        if (binding.hasErrors()) {
            String msg = binding.getAllErrors().get(0).getDefaultMessage();
            throw new BusinessException(msg != null ? msg : "Vui lòng điền đầy đủ thông tin địa chỉ");
        }
        UserAddress saved = addressService.create(me.id(), form);
        return Map.of(
                "ok", true,
                "id", saved.getId(),
                "recipientName", saved.getRecipientName(),
                "phone", saved.getPhone(),
                "fullAddress", saved.getFullAddress(),
                "defaultAddress", saved.isDefaultAddress()
        );
    }
}
