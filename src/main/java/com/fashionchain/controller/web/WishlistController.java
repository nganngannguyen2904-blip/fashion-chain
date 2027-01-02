package com.fashionchain.controller.web;

import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.CartService;
import com.fashionchain.service.ProductService;
import com.fashionchain.service.WishlistService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;
    private final ProductService productService;
    private final CartService cartService;

    public WishlistController(WishlistService wishlistService, ProductService productService, CartService cartService) {
        this.wishlistService = wishlistService;
        this.productService = productService;
        this.cartService = cartService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserDetails me, Model model) {
        var items = wishlistService.list(me.id());
        var products = items.stream().map(w -> w.getProduct()).toList();
        model.addAttribute("items", items);
        model.addAttribute("stats", productService.cardStats(products));
        return "shop/wishlist";
    }

    @PostMapping("/toggle")
    public String toggle(@AuthenticationPrincipal AppUserDetails me,
                         @RequestParam Long productId,
                         @RequestHeader(value = "Referer", required = false) String referer) {
        wishlistService.toggle(me.id(), productId);
        return "redirect:" + (referer != null && referer.startsWith("/") ? referer : "/wishlist");
    }

    @PostMapping("/{productId}/remove")
    public String remove(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long productId) {
        wishlistService.remove(me.id(), productId);
        return "redirect:/wishlist?saved";
    }

    @PostMapping("/{productId}/move-to-cart")
    public String moveToCart(@AuthenticationPrincipal AppUserDetails me,
                             @PathVariable Long productId,
                             RedirectAttributes redirect) {
        try {
            var product = productService.getForEdit(productId);
            var detail = productService.detail(product.getSlug());
            var firstInStock = detail.variants().stream().filter(v -> v.total() > 0).findFirst()
                    .orElseThrow(() -> new BusinessException("Sản phẩm hiện tạm hết hàng trên toàn chuỗi"));
            cartService.addItem(me.id(), firstInStock.id(), 1);
            wishlistService.remove(me.id(), productId);
            redirect.addFlashAttribute("toast", "Đã chuyển \"" + product.getName() + "\" vào giỏ hàng");
            return "redirect:/cart";
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/wishlist";
        }
    }
}
