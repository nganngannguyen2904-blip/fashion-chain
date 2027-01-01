package com.fashionchain.controller.web;

import com.fashionchain.dto.AddressForm;
import com.fashionchain.dto.PasswordChangeForm;
import com.fashionchain.dto.ProfileUpdateForm;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProfileController {

    private final UserService userService;
    private final AddressService addressService;
    private final OrderService orderService;
    private final WishlistService wishlistService;
    private final ReviewService reviewService;
    private final ReturnService returnService;
    private final NotificationService notificationService;

    public ProfileController(UserService userService, AddressService addressService, OrderService orderService,
                             WishlistService wishlistService, ReviewService reviewService,
                             ReturnService returnService, NotificationService notificationService) {
        this.userService = userService;
        this.addressService = addressService;
        this.orderService = orderService;
        this.wishlistService = wishlistService;
        this.reviewService = reviewService;
        this.returnService = returnService;
        this.notificationService = notificationService;
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal AppUserDetails me,
                          @RequestParam(defaultValue = "overview") String tab,
                          Model model) {
        User user = userService.get(me.id());
        model.addAttribute("user", user);
        model.addAttribute("tab", tab);

        if (!model.containsAttribute("profileForm")) {
            ProfileUpdateForm pf = new ProfileUpdateForm();
            pf.setFullName(user.getFullName());
            pf.setPhone(user.getPhone());
            model.addAttribute("profileForm", pf);
        }
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new PasswordChangeForm());
        }
        if (!model.containsAttribute("addressForm")) {
            AddressForm af = new AddressForm();
            af.setRecipientName(user.getFullName());
            af.setPhone(user.getPhone());
            model.addAttribute("addressForm", af);
        }

        model.addAttribute("addresses", addressService.listForUser(me.id()));
        model.addAttribute("notifications", notificationService.inbox(me.id()).items());
        if (me.hasRole(Role.CUSTOMER)) {
            model.addAttribute("recentOrders", orderService.listForCustomer(me.id(), PageRequest.of(0, 5)).getContent());
            model.addAttribute("wishlist", wishlistService.list(me.id()));
            model.addAttribute("myReviews", reviewService.listByCustomer(me.id()));
            model.addAttribute("myReturns", returnService.listForCustomer(me.id()));
        }
        return "profile";
    }

    @PostMapping("/profile/update")
    public String updateProfile(@AuthenticationPrincipal AppUserDetails me,
                                @Valid @ModelAttribute("profileForm") ProfileUpdateForm form,
                                BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            return profile(me, "overview", model);
        }
        userService.updateProfile(me.id(), form);
        return "redirect:/profile?saved";
    }

    @PostMapping("/profile/password")
    public String changePassword(@AuthenticationPrincipal AppUserDetails me,
                                 @Valid @ModelAttribute("passwordForm") PasswordChangeForm form,
                                 BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            return profile(me, "security", model);
        }
        try {
            userService.changePassword(me.id(), form);
            return "redirect:/profile?tab=security&saved";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return profile(me, "security", model);
        }
    }

    @PostMapping("/profile/avatar")
    public String avatar(@AuthenticationPrincipal AppUserDetails me,
                         @RequestParam(required = false) MultipartFile avatar, Model model) {
        try {
            userService.updateAvatar(me.id(), avatar);
            return "redirect:/profile?saved";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return profile(me, "overview", model);
        }
    }

    @PostMapping("/profile/addresses")
    public String addAddress(@AuthenticationPrincipal AppUserDetails me,
                             @Valid @ModelAttribute("addressForm") AddressForm form,
                             BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            return profile(me, "addresses", model);
        }
        addressService.create(me.id(), form);
        return "redirect:/profile?tab=addresses&saved";
    }

    @PostMapping("/profile/addresses/{id}/default")
    public String setDefaultAddress(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id) {
        addressService.setDefault(me.id(), id);
        return "redirect:/profile?tab=addresses&saved";
    }

    @PostMapping("/profile/addresses/{id}/delete")
    public String deleteAddress(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id) {
        addressService.delete(me.id(), id);
        return "redirect:/profile?tab=addresses&saved";
    }

    @GetMapping("/notifications")
    public String notifications(@AuthenticationPrincipal AppUserDetails me,
                                @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("notifications", notificationService.history(me.id(), PageRequest.of(Math.max(page, 0), 20)));
        return "notifications";
    }

    @PostMapping("/notifications/read-all")
    public String readAllNotifications(@AuthenticationPrincipal AppUserDetails me, RedirectAttributes redirect) {
        notificationService.markAllRead(me.id());
        redirect.addAttribute("saved", "");
        return "redirect:/notifications";
    }
}
