package com.fashionchain.controller.api;

import com.fashionchain.dto.VoucherPreview;
import com.fashionchain.entity.enums.DeliveryMethod;
import com.fashionchain.repository.CartItemRepository;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.CartService;
import com.fashionchain.service.ShippingService;
import com.fashionchain.service.VoucherService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/vouchers")
public class VoucherApiController {

    private final VoucherService voucherService;
    private final CartItemRepository cartItemRepository;
    private final CartService cartService;
    private final ShippingService shippingService;

    public VoucherApiController(VoucherService voucherService, CartItemRepository cartItemRepository,
                                CartService cartService, ShippingService shippingService) {
        this.voucherService = voucherService;
        this.cartItemRepository = cartItemRepository;
        this.cartService = cartService;
        this.shippingService = shippingService;
    }

    @GetMapping("/preview")
    public VoucherPreview preview(@AuthenticationPrincipal AppUserDetails me,
                                  @RequestParam String code,
                                  @RequestParam(defaultValue = "STANDARD") DeliveryMethod deliveryMethod) {
        var cartItems = cartItemRepository.findByUserId(me.id());
        if (cartItems.isEmpty()) {
            return VoucherPreview.error("Giỏ hàng đang trống");
        }
        var view = cartService.view(me.id());
        BigDecimal shippingTotal = view.groups().stream()
                .map(g -> shippingService.calculateFee(g.subtotal(), deliveryMethod))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return voucherService.preview(me.id(), code, cartItems, shippingTotal);
    }
}
