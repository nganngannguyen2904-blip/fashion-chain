package com.fashionchain.controller.web;

import com.fashionchain.dto.ProductFilter;
import com.fashionchain.dto.ReviewForm;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.enums.FitRating;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.BranchService;
import com.fashionchain.service.CategoryService;
import com.fashionchain.service.FitGuideService;
import com.fashionchain.service.ProductColorService;
import com.fashionchain.service.ProductQaService;
import com.fashionchain.service.ProductService;
import com.fashionchain.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.*;

@Controller
public class ShopController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ReviewService reviewService;
    private final BranchService branchService;
    private final ProductColorService productColorService;
    private final FitGuideService fitGuideService;
    private final ProductQaService productQaService;

    public ShopController(ProductService productService, CategoryService categoryService,
                          ReviewService reviewService, BranchService branchService,
                          ProductColorService productColorService,
                          FitGuideService fitGuideService,
                          ProductQaService productQaService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.reviewService = reviewService;
        this.branchService = branchService;
        this.productColorService = productColorService;
        this.fitGuideService = fitGuideService;
        this.productQaService = productQaService;
    }

    @GetMapping("/products")
    public String list(@ModelAttribute("filter") ProductFilter filter,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        var products = productService.filter(filter, PageRequest.of(Math.max(page, 0), 18));
        model.addAttribute("products", products);
        model.addAttribute("stats", productService.cardStats(products.getContent()));
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("q", filter.q());
        model.addAttribute("category", filter.category());
        if (filter.category() != null) {
            categoryService.findAll().stream()
                    .filter(c -> c.getId().equals(filter.category()))
                    .findFirst()
                    .ifPresent(c -> model.addAttribute("activeCategory", c));
        }
        model.addAttribute("colors", productService.filterColors());
        model.addAttribute("sizes", productService.filterSizes());
        var base = ServletUriComponentsBuilder.fromCurrentRequest().replaceQueryParam("page");
        Map<String, String> sortUrls = new LinkedHashMap<>();
        ProductFilter.SORTS.forEach(s -> sortUrls.put(s, base.cloneBuilder().replaceQueryParam("sort", s).build().toUriString()));
        model.addAttribute("sortUrls", sortUrls);
        model.addAttribute("filterChips", buildFilterChips(filter, base));
        return "shop/list";
    }

    public record FilterChip(String label, String removeUrl) {}

    private List<FilterChip> buildFilterChips(ProductFilter filter, UriComponentsBuilder base) {
        List<FilterChip> chips = new ArrayList<>();
        if (filter.q() != null && !filter.q().isBlank()) {
            chips.add(new FilterChip("Từ khóa: " + filter.q().trim(),
                    base.cloneBuilder().replaceQueryParam("q").build().toUriString()));
        }
        if (filter.gender() != null) {
            chips.add(new FilterChip("Giới tính: " + filter.gender().getLabel(),
                    base.cloneBuilder().replaceQueryParam("gender").build().toUriString()));
        }
        if (filter.style() != null) {
            chips.add(new FilterChip("Phong cách: " + filter.style().getLabel(),
                    base.cloneBuilder().replaceQueryParam("style").build().toUriString()));
        }
        if (filter.category() != null) {
            String catName = categoryService.findAll().stream()
                    .filter(c -> c.getId().equals(filter.category()))
                    .map(c -> c.getName()).findFirst().orElse("#" + filter.category());
            chips.add(new FilterChip("Loại đồ: " + catName,
                    base.cloneBuilder().replaceQueryParam("category").build().toUriString()));
        }
        if (filter.branch() != null) {
            String brName = branchService.findActive().stream()
                    .filter(b -> b.getId().equals(filter.branch()))
                    .map(b -> b.getName()).findFirst().orElse("#" + filter.branch());
            chips.add(new FilterChip("Chi nhánh: " + brName,
                    base.cloneBuilder().replaceQueryParam("branch").build().toUriString()));
        }
        if (filter.minPrice() != null || filter.maxPrice() != null) {
            String range = (filter.minPrice() != null ? filter.minPrice().toPlainString() + "₫" : "0₫")
                    + " – " + (filter.maxPrice() != null ? filter.maxPrice().toPlainString() + "₫" : "∞");
            chips.add(new FilterChip("Giá: " + range,
                    base.cloneBuilder().replaceQueryParam("minPrice").replaceQueryParam("maxPrice").build().toUriString()));
        }
        if (filter.size() != null && !filter.size().isBlank()) {
            chips.add(new FilterChip("Size: " + filter.size(),
                    base.cloneBuilder().replaceQueryParam("size").build().toUriString()));
        }
        if (filter.color() != null && !filter.color().isBlank()) {
            chips.add(new FilterChip("Màu: " + filter.color(),
                    base.cloneBuilder().replaceQueryParam("color").build().toUriString()));
        }
        if (Boolean.TRUE.equals(filter.onSale())) {
            chips.add(new FilterChip("Đang giảm giá",
                    base.cloneBuilder().replaceQueryParam("onSale").build().toUriString()));
        }
        if (Boolean.TRUE.equals(filter.inStockOnly())) {
            chips.add(new FilterChip("Còn hàng",
                    base.cloneBuilder().replaceQueryParam("inStockOnly").build().toUriString()));
        }
        return chips;
    }

    @GetMapping("/products/{slug}")
    public String detail(@PathVariable String slug,
                         @RequestParam(required = false) String color,
                         @RequestParam(defaultValue = "0") int reviewPage,
                         @AuthenticationPrincipal AppUserDetails me,
                         Model model) {
        var view = productService.detail(slug);
        Product product = view.product();
        var related = productService.relatedProducts(product);
        var mixMatch = productService.mixMatchProducts(product);
        List<Product> statsList = new ArrayList<>();
        statsList.add(product);
        statsList.addAll(related);
        statsList.addAll(mixMatch);

        var colorMedia = view.colorMedia() != null ? view.colorMedia() : productColorService.buildProductMedia(product);
        String initialMainImageUrl = colorMedia.fallbackImageUrl();
        if (!colorMedia.colors().isEmpty()) {
            String normalizedQuery = color == null ? "" : ProductColorService.normalizeCode(color);
            var matchedColor = colorMedia.colors().stream()
                    .filter(c -> !normalizedQuery.isEmpty()
                            && (c.code().equalsIgnoreCase(normalizedQuery)
                                || c.name().equalsIgnoreCase(color.trim())))
                    .findFirst()
                    .orElse(colorMedia.colors().get(0));
            if (matchedColor.primaryImageUrl() != null && !matchedColor.primaryImageUrl().isBlank()) {
                initialMainImageUrl = matchedColor.primaryImageUrl();
            }
        }

        model.addAttribute("view", view);
        model.addAttribute("colorMedia", colorMedia);
        model.addAttribute("initialColor", color);
        model.addAttribute("initialMainImageUrl", initialMainImageUrl);
        model.addAttribute("images", productService.listImages(product.getId()));
        model.addAttribute("stats", productService.cardStats(statsList));
        model.addAttribute("mixMatch", mixMatch);
        model.addAttribute("related", related);
        model.addAttribute("reviews", reviewService.listApproved(product.getId(), PageRequest.of(Math.max(reviewPage, 0), 6)));
        model.addAttribute("ratingSummary", reviewService.summary(product.getId()));
        model.addAttribute("fitStats", fitGuideService.getStats(product.getId()));
        model.addAttribute("fitRatings", FitRating.values());
        model.addAttribute("productQuestions", productQaService.listPublicAnswered(product.getId()));
        if (me != null && me.hasRole(Role.CUSTOMER)) {
            model.addAttribute("eligibleOrders", reviewService.eligibleOrders(me.id(), product.getId()));
        } else {
            model.addAttribute("eligibleOrders", List.of());
        }
        if (!model.containsAttribute("reviewForm")) {
            model.addAttribute("reviewForm", new ReviewForm());
        }
        return "shop/detail";
    }

    @PostMapping("/products/{slug}/reviews")
    public String submitReview(@PathVariable String slug,
                               @AuthenticationPrincipal AppUserDetails me,
                               @Valid @ModelAttribute("reviewForm") ReviewForm form,
                               BindingResult binding,
                               @RequestParam(required = false) MultipartFile image,
                               RedirectAttributes redirect) {
        if (me == null || !me.hasRole(Role.CUSTOMER)) {
            return "redirect:/auth/login";
        }
        var view = productService.detail(slug);
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("reviewError", "Vui lòng chọn đơn hàng và mức đánh giá 1-5 sao");
            return "redirect:/products/" + slug + "#reviews";
        }
        try {
            reviewService.create(me.id(), view.product().getId(), form, image);
            redirect.addFlashAttribute("reviewSaved", "Cảm ơn bạn đã gửi đánh giá sản phẩm!");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("reviewError", e.getMessage());
        }
        return "redirect:/products/" + slug + "#reviews";
    }

    @PostMapping("/products/{slug}/fit-feedback")
    public String submitFitFeedback(@PathVariable String slug,
                                    @AuthenticationPrincipal AppUserDetails me,
                                    @RequestParam Long orderId,
                                    @RequestParam FitRating fitRating,
                                    @RequestParam(required = false) String note,
                                    RedirectAttributes redirect) {
        if (me == null || !me.hasRole(Role.CUSTOMER)) return "redirect:/auth/login";
        var view = productService.detail(slug);
        try {
            fitGuideService.submitFeedback(me.id(), view.product().getId(), orderId, fitRating, note);
            redirect.addFlashAttribute("toast", "Cảm ơn bạn đã gửi phản hồi phom dáng (Fit Guide)!");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/products/" + slug + "#fit-guide";
    }

    @PostMapping("/products/{slug}/questions")
    public String askQuestion(@PathVariable String slug,
                              @AuthenticationPrincipal AppUserDetails me,
                              @RequestParam String question,
                              RedirectAttributes redirect) {
        if (me == null || !me.hasRole(Role.CUSTOMER)) return "redirect:/auth/login";
        var view = productService.detail(slug);
        try {
            productQaService.ask(me.id(), view.product().getId(), question);
            redirect.addFlashAttribute("toast", "Câu hỏi của bạn đã được gửi. Nhân viên NẾP sẽ phản hồi sớm nhất!");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/products/" + slug + "#product-qa";
    }

    /** Trang giới thiệu hệ thống cửa hàng (Find A Store — 3 Miền, 7 Chi nhánh). */
    @GetMapping("/stores")
    public String stores(Model model) {
        model.addAttribute("branches", branchService.findActive());
        model.addAttribute("regionGroups", branchService.groupedByRegion(true, null));
        return "shop/stores";
    }
}
