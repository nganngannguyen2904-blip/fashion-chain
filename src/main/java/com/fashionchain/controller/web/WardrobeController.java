package com.fashionchain.controller.web;

import com.fashionchain.entity.WardrobeItem;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.OutfitStudioService;
import com.fashionchain.service.WardrobeService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/wardrobe")
public class WardrobeController {

    private final WardrobeService wardrobeService;
    private final OutfitStudioService outfitStudioService;

    public WardrobeController(WardrobeService wardrobeService, OutfitStudioService outfitStudioService) {
        this.wardrobeService = wardrobeService;
        this.outfitStudioService = outfitStudioService;
    }

    @GetMapping
    public String index(@AuthenticationPrincipal AppUserDetails me,
                        @RequestParam(required = false) String category,
                        @RequestParam(required = false) String color,
                        @RequestParam(required = false) String q,
                        @RequestParam(defaultValue = "false") boolean showHidden,
                        Model model) {
        wardrobeService.ensureSyncedForUser(me.id());
        List<WardrobeItem> items = wardrobeService.listForCustomer(me.id(), category, color, q, showHidden);
        List<String> categories = items.stream()
                .map(WardrobeItem::getCategoryName)
                .filter(c -> c != null && !c.isBlank())
                .distinct()
                .toList();
        List<String> colors = items.stream()
                .map(WardrobeItem::getColor)
                .filter(c -> c != null && !c.isBlank())
                .distinct()
                .toList();

        model.addAttribute("items", items);
        model.addAttribute("categories", categories);
        model.addAttribute("colors", colors);
        model.addAttribute("outfits", outfitStudioService.listForCustomer(me.id()));
        model.addAttribute("filterCategory", category);
        model.addAttribute("filterColor", color);
        model.addAttribute("filterQ", q);
        model.addAttribute("showHidden", showHidden);
        return "experience/wardrobe";
    }

    @PostMapping("/{id}/favorite")
    public String toggleFavorite(@AuthenticationPrincipal AppUserDetails me,
                                 @PathVariable Long id,
                                 RedirectAttributes ra) {
        try {
            wardrobeService.toggleFavorite(me.id(), id);
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/wardrobe";
    }

    @PostMapping("/{id}/hide")
    public String toggleHidden(@AuthenticationPrincipal AppUserDetails me,
                               @PathVariable Long id,
                               RedirectAttributes ra) {
        try {
            wardrobeService.toggleHidden(me.id(), id);
            ra.addFlashAttribute("toast", "Đã cập nhật trạng thái hiển thị trong tủ đồ");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/wardrobe";
    }
}
