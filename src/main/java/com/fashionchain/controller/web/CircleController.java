package com.fashionchain.controller.web;

import com.fashionchain.entity.enums.LoyaltyTier;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.FitGuideService;
import com.fashionchain.service.LoyaltyService;
import com.fashionchain.service.ReferralService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/circle")
public class CircleController {

    private final LoyaltyService loyaltyService;
    private final ReferralService referralService;
    private final FitGuideService fitGuideService;

    public CircleController(LoyaltyService loyaltyService,
                            ReferralService referralService,
                            FitGuideService fitGuideService) {
        this.loyaltyService = loyaltyService;
        this.referralService = referralService;
        this.fitGuideService = fitGuideService;
    }

    @GetMapping
    public String index(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("account", loyaltyService.getOrCreateAccount(me.id()));
        model.addAttribute("transactions", loyaltyService.history(me.id()));
        model.addAttribute("tiers", LoyaltyTier.values());
        model.addAttribute("referralCode", referralService.getOrCreateCode(me.id()));
        model.addAttribute("referrals", referralService.listReferredBy(me.id()));
        model.addAttribute("appliedReferral", referralService.findAppliedBy(me.id()).orElse(null));
        model.addAttribute("sizePreferences", fitGuideService.listPreferences(me.id()));
        return "experience/circle";
    }

    @PostMapping("/referral/apply")
    public String applyReferral(@AuthenticationPrincipal AppUserDetails me,
                                @RequestParam String code,
                                RedirectAttributes ra) {
        try {
            referralService.applyReferralCode(me.id(), code);
            ra.addFlashAttribute("toast", "Đã ghi nhận mã giới thiệu! Bạn và người giới thiệu sẽ nhận ngay "
                    + ReferralService.REFERRAL_REWARD_POINTS + " điểm khi bạn hoàn thành đơn hàng đầu tiên từ 300.000 ₫.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/circle";
    }

    @PostMapping("/size-preference")
    public String saveSizePref(@AuthenticationPrincipal AppUserDetails me,
                               @RequestParam String categoryGroup,
                               @RequestParam String preferredSize,
                               RedirectAttributes ra) {
        try {
            fitGuideService.savePreference(me.id(), categoryGroup, preferredSize);
            ra.addFlashAttribute("toast", "Đã lưu size thường dùng cho nhóm " + categoryGroup);
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/circle";
    }
}
