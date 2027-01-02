package com.fashionchain.controller.api;

import com.fashionchain.dto.VoucherPreview;
import com.fashionchain.entity.SavedVoucher;
import com.fashionchain.entity.enums.DeliveryMethod;
import com.fashionchain.repository.CartItemRepository;
import com.fashionchain.repository.SavedVoucherRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.CartService;
import com.fashionchain.service.ShippingService;
import com.fashionchain.service.VoucherService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/vouchers")
public class VoucherApiController {

    private final VoucherService voucherService;
    private final CartItemRepository cartItemRepository;
    private final CartService cartService;
    private final ShippingService shippingService;
    private final SavedVoucherRepository savedVoucherRepository;
    private final UserRepository userRepository;

    public VoucherApiController(VoucherService voucherService, CartItemRepository cartItemRepository,
                                CartService cartService, ShippingService shippingService,
                                SavedVoucherRepository savedVoucherRepository, UserRepository userRepository) {
        this.voucherService = voucherService;
        this.cartItemRepository = cartItemRepository;
        this.cartService = cartService;
        this.shippingService = shippingService;
        this.savedVoucherRepository = savedVoucherRepository;
        this.userRepository = userRepository;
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

    @GetMapping("/saved")
    @Transactional(readOnly = true)
    public List<SavedVoucherDto> listSaved(@AuthenticationPrincipal AppUserDetails me) {
        return savedVoucherRepository.findByUserIdOrderBySavedAtDesc(me.id()).stream()
                .map(v -> new SavedVoucherDto(v.getVoucherCode(), v.getLabel() != null ? v.getLabel() : ""))
                .toList();
    }

    @PostMapping("/saved")
    @Transactional
    public ResponseEntity<SavedVoucherDto> save(@AuthenticationPrincipal AppUserDetails me,
                                                @RequestBody SaveVoucherRequest req) {
        String code = req.code() == null ? "" : req.code().trim().toUpperCase(Locale.ROOT);
        if (code.isEmpty() || code.length() > 40) {
            return ResponseEntity.badRequest().build();
        }
        String label = req.label() == null ? "" : req.label().trim();
        if (label.length() > 200) label = label.substring(0, 200);

        SavedVoucher entity = savedVoucherRepository.findByUserIdAndVoucherCode(me.id(), code)
                .orElseGet(() -> {
                    SavedVoucher s = new SavedVoucher();
                    s.setUser(userRepository.getReferenceById(me.id()));
                    s.setVoucherCode(code);
                    return s;
                });
        if (!label.isEmpty()) entity.setLabel(label);
        entity.setSavedAt(LocalDateTime.now());
        savedVoucherRepository.save(entity);
        return ResponseEntity.ok(new SavedVoucherDto(entity.getVoucherCode(), entity.getLabel() != null ? entity.getLabel() : ""));
    }

    @DeleteMapping("/saved/{code}")
    @Transactional
    public ResponseEntity<Map<String, Object>> removeSaved(@AuthenticationPrincipal AppUserDetails me,
                                                           @PathVariable String code) {
        String norm = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        savedVoucherRepository.deleteByUserIdAndVoucherCode(me.id(), norm);
        return ResponseEntity.ok(Map.of("ok", true, "code", norm));
    }

    public record SaveVoucherRequest(String code, String label) {}
    public record SavedVoucherDto(String code, String label) {}
}
