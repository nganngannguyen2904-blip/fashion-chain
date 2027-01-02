package com.fashionchain.controller.web;

import com.fashionchain.entity.CustomerOutfit;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.WardrobeItem;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.CategoryRepository;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.OutfitStudioService;
import com.fashionchain.service.WardrobeService;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/outfits")
public class OutfitStudioController {

    private final OutfitStudioService outfitStudioService;
    private final WardrobeService wardrobeService;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public OutfitStudioController(OutfitStudioService outfitStudioService,
                                  WardrobeService wardrobeService,
                                  ProductRepository productRepository,
                                  CategoryRepository categoryRepository) {
        this.outfitStudioService = outfitStudioService;
        this.wardrobeService = wardrobeService;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @GetMapping
    public String studio(@AuthenticationPrincipal AppUserDetails me,
                         @RequestParam(required = false) Long activeId,
                         @RequestParam(required = false) Long categoryId,
                         Model model) {
        wardrobeService.ensureSyncedForUser(me.id());
        List<OutfitStudioService.OutfitSummary> outfits = outfitStudioService.listForCustomer(me.id());
        OutfitStudioService.OutfitSummary active = null;
        if (activeId != null) {
            active = outfits.stream().filter(o -> o.outfit().getId().equals(activeId)).findFirst().orElse(null);
        }
        if (active == null && !outfits.isEmpty()) {
            active = outfits.get(0);
        }

        List<Product> catalog = categoryId != null
                ? productRepository.findByActiveTrueAndCategoryIdOrderByIdDesc(categoryId, PageRequest.of(0, 24)).getContent()
                : productRepository.findByActiveTrueOrderByIdDesc(PageRequest.of(0, 24)).getContent();
        List<WardrobeItem> wardrobe = wardrobeService.listForCustomer(me.id(), null, null, null, false).stream()
                .filter(w -> !w.isReturned() && w.getProduct() != null)
                .toList();

        model.addAttribute("outfits", outfits);
        model.addAttribute("activeOutfit", active);
        model.addAttribute("catalogProducts", catalog);
        model.addAttribute("wardrobeItems", wardrobe);
        model.addAttribute("categories", categoryRepository.findAll());
        model.addAttribute("selectedCategoryId", categoryId);
        return "experience/outfits";
    }

    @PostMapping
    public String create(@AuthenticationPrincipal AppUserDetails me,
                         @RequestParam String name,
                         @RequestParam(required = false) String description,
                         RedirectAttributes ra) {
        try {
            CustomerOutfit created = outfitStudioService.create(me.id(), name, description);
            ra.addFlashAttribute("toast", "Đã tạo bộ phối đồ \"" + created.getName() + "\"");
            return "redirect:/outfits?activeId=" + created.getId();
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/outfits";
        }
    }

    @PostMapping("/{id}/rename")
    public String rename(@AuthenticationPrincipal AppUserDetails me,
                         @PathVariable Long id,
                         @RequestParam String name,
                         @RequestParam(required = false) String description,
                         RedirectAttributes ra) {
        try {
            outfitStudioService.rename(me.id(), id, name, description);
            ra.addFlashAttribute("toast", "Đã cập nhật tên bộ phối đồ");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/outfits?activeId=" + id;
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal AppUserDetails me,
                         @PathVariable Long id,
                         RedirectAttributes ra) {
        try {
            outfitStudioService.delete(me.id(), id);
            ra.addFlashAttribute("toast", "Đã xóa bộ phối đồ");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/outfits";
    }

    @PostMapping("/{id}/items/catalog")
    public String addCatalogItem(@AuthenticationPrincipal AppUserDetails me,
                                 @PathVariable Long id,
                                 @RequestParam Long productId,
                                 @RequestParam(required = false) Long variantId,
                                 @RequestParam(defaultValue = "TOP") String slotLabel,
                                 RedirectAttributes ra) {
        try {
            outfitStudioService.addCatalogItem(me.id(), id, productId, variantId, slotLabel);
            ra.addFlashAttribute("toast", "Đã thêm sản phẩm vào bộ phối đồ");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/outfits?activeId=" + id;
    }

    @PostMapping("/{id}/items/wardrobe")
    public String addWardrobeItem(@AuthenticationPrincipal AppUserDetails me,
                                  @PathVariable Long id,
                                  @RequestParam Long wardrobeItemId,
                                  @RequestParam(defaultValue = "WARDROBE") String slotLabel,
                                  RedirectAttributes ra) {
        try {
            outfitStudioService.addWardrobeItem(me.id(), id, wardrobeItemId, slotLabel);
            ra.addFlashAttribute("toast", "Đã thêm món đồ từ Tủ đồ cá nhân vào outfit");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/outfits?activeId=" + id;
    }

    @PostMapping("/{id}/items/{itemId}/remove")
    public String removeItem(@AuthenticationPrincipal AppUserDetails me,
                             @PathVariable Long id,
                             @PathVariable Long itemId,
                             RedirectAttributes ra) {
        try {
            outfitStudioService.removeItem(me.id(), id, itemId);
            ra.addFlashAttribute("toast", "Đã gỡ món đồ khỏi outfit");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/outfits?activeId=" + id;
    }

    @PostMapping("/{id}/add-to-cart")
    public String addToCart(@AuthenticationPrincipal AppUserDetails me,
                            @PathVariable Long id,
                            @RequestParam(required = false) Long branchId,
                            RedirectAttributes ra) {
        try {
            var res = outfitStudioService.addOutfitToCart(me.id(), id, branchId);
            String msg = "Đã thêm " + res.addedCount() + " sản phẩm từ outfit vào giỏ hàng.";
            if (!res.skippedReasons().isEmpty()) {
                msg += " Một số món bỏ qua: " + String.join("; ", res.skippedReasons());
            }
            ra.addFlashAttribute("toast", msg);
            return "redirect:/cart";
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/outfits?activeId=" + id;
        }
    }
}
