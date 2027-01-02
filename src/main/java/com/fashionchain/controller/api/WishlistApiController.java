package com.fashionchain.controller.api;

import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.WishlistService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistApiController {

    private final WishlistService wishlistService;

    public WishlistApiController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @PostMapping("/toggle/{productId}")
    public Map<String, Object> toggle(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long productId) {
        boolean liked = wishlistService.toggle(me.id(), productId);
        long count = wishlistService.count(me.id());
        return Map.of("liked", liked, "count", count);
    }
}
