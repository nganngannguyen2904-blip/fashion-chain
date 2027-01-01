package com.fashionchain.controller.web;

import com.fashionchain.entity.Category;
import com.fashionchain.entity.StoreBranch;
import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.entity.enums.ProductGender;
import com.fashionchain.entity.enums.ProductStyle;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.security.GuestCartCookie;
import com.fashionchain.service.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.Set;

/** Dữ liệu dùng chung cho header/footer/sidebar của mọi trang Thymeleaf. */
@ControllerAdvice(basePackages = "com.fashionchain.controller.web")
public class WebModelAdvice {

    public static final String BRANCH_COOKIE = "FC_BRANCH";

    private final CategoryService categoryService;
    private final BranchService branchService;
    private final CartService cartService;
    private final StatsService statsService;
    private final WishlistService wishlistService;
    private final BranchInventoryRepository inventoryRepository;

    public WebModelAdvice(CategoryService categoryService, BranchService branchService, CartService cartService,
                          StatsService statsService, WishlistService wishlistService,
                          BranchInventoryRepository inventoryRepository) {
        this.categoryService = categoryService;
        this.branchService = branchService;
        this.cartService = cartService;
        this.statsService = statsService;
        this.wishlistService = wishlistService;
        this.inventoryRepository = inventoryRepository;
    }

    @ModelAttribute("pageBaseUrl")
    public String pageBaseUrl() {
        String url = ServletUriComponentsBuilder.fromCurrentRequest()
                .replaceQueryParam("page").replaceQueryParam("saved").build().toUriString();
        return url + (url.contains("?") ? "&" : "?");
    }

    @ModelAttribute("navCategories")
    public List<Category> navCategories() {
        return categoryService.findAll();
    }

    @ModelAttribute("navStyles")
    public ProductStyle[] navStyles() {
        return ProductStyle.values();
    }

    @ModelAttribute("navGenders")
    public ProductGender[] navGenders() {
        return ProductGender.values();
    }

    @ModelAttribute("navBranches")
    public List<StoreBranch> navBranches() {
        return branchService.findActive();
    }

    @ModelAttribute("preferredBranchId")
    public Long preferredBranchId(@CookieValue(name = BRANCH_COOKIE, required = false) String cookie) {
        return parseBranch(cookie, branchService.findActive());
    }

    @ModelAttribute("cartCount")
    public Long cartCount(@AuthenticationPrincipal AppUserDetails me,
                          @CookieValue(name = GuestCartCookie.NAME, required = false) String guestCartCookie) {
        if (me != null) {
            return me.hasRole(Role.CUSTOMER) ? cartService.lineCount(me.id()) : null;
        }
        int guestLines = GuestCartCookie.parse(guestCartCookie).size();
        return guestLines > 0 ? (long) guestLines : null;
    }

    @ModelAttribute("wishlistCount")
    public Long wishlistCount(@AuthenticationPrincipal AppUserDetails me) {
        return me != null && me.hasRole(Role.CUSTOMER) ? wishlistService.count(me.id()) : null;
    }

    @ModelAttribute("wishlistIds")
    public Set<Long> wishlistIds(@AuthenticationPrincipal AppUserDetails me) {
        return me != null && me.hasRole(Role.CUSTOMER) ? wishlistService.productIds(me.id()) : Set.of();
    }

    @ModelAttribute("pendingOrders")
    public Long pendingOrders(@AuthenticationPrincipal AppUserDetails me) {
        if (me == null || me.hasRole(Role.CUSTOMER)) {
            return null;
        }
        return statsService.statusCounts(me.hasRole(Role.ADMIN) ? null : me.branchId()).getOrDefault(OrderStatus.PENDING, 0L);
    }

    @ModelAttribute("lowStockAlertCount")
    public Long lowStockAlertCount(@AuthenticationPrincipal AppUserDetails me) {
        if (me == null || me.hasRole(Role.CUSTOMER)) {
            return null;
        }
        Long scope = me.hasRole(Role.ADMIN) ? null : me.branchId();
        return inventoryRepository.countLowStock(scope) + inventoryRepository.countOutOfStock(scope);
    }

    static Long parseBranch(String value, List<StoreBranch> active) {
        if (value == null || !value.matches("\\d{1,9}")) {
            return null;
        }
        Long id = Long.valueOf(value);
        return active.stream().anyMatch(b -> b.getId().equals(id)) ? id : null;
    }
}
