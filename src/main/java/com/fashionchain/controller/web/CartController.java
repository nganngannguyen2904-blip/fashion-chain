package com.fashionchain.controller.web;

import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.security.GuestCartCookie;
import com.fashionchain.security.GuestCartCookie.GuestLine;
import com.fashionchain.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/** Giỏ hàng cho cả khách vãng lai (cookie) và khách đã đăng nhập (DB). Nhân viên/Admin bị chặn 403 ở SecurityConfig. */
@Controller
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public String view(@AuthenticationPrincipal AppUserDetails me, HttpServletRequest request, Model model) {
        if (me != null) {
            model.addAttribute("cart", cartService.view(me.id()));
        } else {
            model.addAttribute("cart", cartService.viewGuest(GuestCartCookie.read(request)));
        }
        return "cart/index";
    }

    /** branchId: chi nhánh lấy hàng (null = tự chọn). buyNow: "Mua ngay", thêm rồi tới thẳng trang đặt hàng. */
    @PostMapping("/add")
    public String add(@AuthenticationPrincipal AppUserDetails me, @RequestParam Long variantId,
                      @RequestParam(defaultValue = "1") int quantity,
                      @RequestParam(defaultValue = "false") boolean buyNow,
                      @RequestParam(required = false) Long branchId,
                      HttpServletRequest request, HttpServletResponse response, Model model) {
        if (me != null) {
            return run(me, request, model, () -> cartService.addItem(me.id(), variantId, quantity, branchId),
                    buyNow ? "redirect:/orders/checkout" : "redirect:/cart?added");
        }
        return run(null, request, model, () -> {
            List<GuestLine> current = new ArrayList<>(GuestCartCookie.read(request));
            int existingQty = current.stream()
                    .filter(l -> l.variantId().equals(variantId))
                    .mapToInt(GuestLine::quantity).findFirst().orElse(0);
            Long existingBranch = current.stream()
                    .filter(l -> l.variantId().equals(variantId))
                    .map(GuestLine::branchId).findFirst().orElse(null);
            GuestLine validated = cartService.validateGuestLine(
                    variantId, existingQty + quantity, branchId != null ? branchId : existingBranch);
            current.removeIf(l -> l.variantId().equals(variantId));
            current.add(validated);
            GuestCartCookie.write(response, current);
        }, buyNow ? "redirect:/auth/login?next=/orders/checkout" : "redirect:/cart?added");
    }

    @PostMapping("/update")
    public String update(@AuthenticationPrincipal AppUserDetails me, @RequestParam Long variantId,
                         @RequestParam int quantity,
                         HttpServletRequest request, HttpServletResponse response, Model model) {
        if (me != null) {
            return run(me, request, model, () -> cartService.updateQuantity(me.id(), variantId, quantity), "redirect:/cart");
        }
        return run(null, request, model, () -> {
            List<GuestLine> current = new ArrayList<>(GuestCartCookie.read(request));
            Long branchId = current.stream().filter(l -> l.variantId().equals(variantId))
                    .map(GuestLine::branchId).findFirst().orElse(null);
            GuestLine validated = cartService.validateGuestLine(variantId, quantity, branchId);
            current.removeIf(l -> l.variantId().equals(variantId));
            current.add(validated);
            GuestCartCookie.write(response, current);
        }, "redirect:/cart");
    }

    @PostMapping("/branch")
    public String changeBranch(@AuthenticationPrincipal AppUserDetails me, @RequestParam Long variantId,
                               @RequestParam Long branchId,
                               HttpServletRequest request, HttpServletResponse response, Model model) {
        if (me != null) {
            return run(me, request, model, () -> cartService.changeBranch(me.id(), variantId, branchId), "redirect:/cart");
        }
        return run(null, request, model, () -> {
            List<GuestLine> current = new ArrayList<>(GuestCartCookie.read(request));
            int qty = current.stream().filter(l -> l.variantId().equals(variantId))
                    .mapToInt(GuestLine::quantity).findFirst().orElse(1);
            GuestLine validated = cartService.validateGuestLine(variantId, qty, branchId);
            current.removeIf(l -> l.variantId().equals(variantId));
            current.add(validated);
            GuestCartCookie.write(response, current);
        }, "redirect:/cart");
    }

    @PostMapping("/remove")
    public String remove(@AuthenticationPrincipal AppUserDetails me, @RequestParam Long variantId,
                         HttpServletRequest request, HttpServletResponse response) {
        if (me != null) {
            cartService.remove(me.id(), variantId);
        } else {
            List<GuestLine> current = new ArrayList<>(GuestCartCookie.read(request));
            current.removeIf(l -> l.variantId().equals(variantId));
            GuestCartCookie.write(response, current);
        }
        return "redirect:/cart";
    }

    /** Lỗi nghiệp vụ (hết hàng, số lượng sai) hiện ngay trên trang giỏ. */
    private String run(AppUserDetails me, HttpServletRequest request, Model model, Runnable action, String success) {
        try {
            action.run();
            return success;
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return view(me, request, model);
        }
    }
}
