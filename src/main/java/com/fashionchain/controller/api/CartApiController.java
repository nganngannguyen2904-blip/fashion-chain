package com.fashionchain.controller.api;

import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.CartService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** API giỏ hàng cho Shop The Look (thêm một hoặc nhiều sản phẩm trong cùng bộ phối đồ). */
@RestController
@RequestMapping("/api/cart")
public class CartApiController {

    private final CartService cartService;

    public CartApiController(CartService cartService) {
        this.cartService = cartService;
    }

    @PostMapping("/batch")
    public Map<String, Object> addBatch(@AuthenticationPrincipal AppUserDetails me,
                                        @RequestBody BatchAddRequest request) {
        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw new BusinessException("Vui lòng chọn ít nhất 1 sản phẩm hợp lệ");
        }
        int added = 0;
        for (BatchItem item : request.items()) {
            if (item.variantId() == null) {
                throw new BusinessException("Vui lòng chọn đầy đủ màu và size cho từng sản phẩm");
            }
            int qty = item.quantity() == null || item.quantity() < 1 ? 1 : item.quantity();
            cartService.addItem(me.id(), item.variantId(), qty, item.branchId());
            added++;
        }
        long cartCount = cartService.lineCount(me.id());
        return Map.of(
                "ok", true,
                "added", added,
                "cartCount", cartCount,
                "message", added == 1 ? "Đã thêm sản phẩm vào giỏ hàng" : "Đã thêm " + added + " sản phẩm trong bộ phối vào giỏ hàng"
        );
    }

    public record BatchAddRequest(List<BatchItem> items) {}
    public record BatchItem(Long variantId, Integer quantity, Long branchId) {}
}
