package com.fashionchain.controller.web;

import com.fashionchain.entity.Product;
import com.fashionchain.repository.ProductVariantRepository;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.LoyaltyService;
import com.fashionchain.service.ProductService;
import com.fashionchain.service.SmartDiscoveryService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/discover")
public class DiscoveryController {

    private final SmartDiscoveryService discoveryService;
    private final ProductService productService;
    private final ProductVariantRepository variantRepository;
    private final LoyaltyService loyaltyService;

    public DiscoveryController(SmartDiscoveryService discoveryService,
                               ProductService productService,
                               ProductVariantRepository variantRepository,
                               LoyaltyService loyaltyService) {
        this.discoveryService = discoveryService;
        this.productService = productService;
        this.variantRepository = variantRepository;
        this.loyaltyService = loyaltyService;
    }

    @GetMapping
    public String index(@AuthenticationPrincipal AppUserDetails me,
                        @RequestParam(required = false) String occasion,
                        @RequestParam(required = false) String style,
                        @RequestParam(required = false) String color,
                        @RequestParam(required = false) String q,
                        Model model) {
        Long userId = me != null ? me.id() : null;
        List<SmartDiscoveryService.ScoredProduct> results = discoveryService.discover(userId, occasion, style, color, q);
        List<Product> products = results.stream().map(SmartDiscoveryService.ScoredProduct::product).toList();

        model.addAttribute("results", results);
        model.addAttribute("stats", productService.cardStats(products));
        model.addAttribute("occasions", SmartDiscoveryService.OCCASIONS);
        model.addAttribute("styles", SmartDiscoveryService.DISCOVERY_STYLES);
        model.addAttribute("colors", productService.filterColors());
        model.addAttribute("selectedOccasion", occasion);
        model.addAttribute("selectedStyle", style);
        model.addAttribute("selectedColor", color);
        model.addAttribute("q", q);

        if (userId != null) {
            model.addAttribute("personalizationEnabled", loyaltyService.getOrCreateAccount(userId).isPersonalizationEnabled());
            model.addAttribute("searchHistory", discoveryService.recentHistory(userId));
        }
        return "experience/discover";
    }

    @PostMapping("/personalization")
    public String togglePersonalization(@AuthenticationPrincipal AppUserDetails me,
                                        @RequestParam boolean enabled,
                                        RedirectAttributes ra) {
        loyaltyService.setPersonalization(me.id(), enabled);
        ra.addFlashAttribute("toast", enabled ? "Đã bật gợi ý cá nhân hóa" : "Đã tắt gợi ý cá nhân hóa");
        return "redirect:/discover";
    }

    @PostMapping("/history/clear")
    public String clearHistory(@AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        discoveryService.clearHistory(me.id());
        ra.addFlashAttribute("toast", "Đã xóa lịch sử tìm kiếm của bạn");
        return "redirect:/discover";
    }
}
