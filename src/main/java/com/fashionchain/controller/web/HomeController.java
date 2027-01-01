package com.fashionchain.controller.web;

import com.fashionchain.dto.ProductFilter;
import com.fashionchain.entity.Product;
import com.fashionchain.service.CampaignService;
import com.fashionchain.service.LookbookService;
import com.fashionchain.service.ProductService;
import com.fashionchain.service.VoucherService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.ArrayList;
import java.util.List;

@Controller
public class HomeController {

    private final ProductService productService;
    private final VoucherService voucherService;
    private final CampaignService campaignService;
    private final LookbookService lookbookService;

    public HomeController(ProductService productService,
                          VoucherService voucherService,
                          CampaignService campaignService,
                          LookbookService lookbookService) {
        this.productService = productService;
        this.voucherService = voucherService;
        this.campaignService = campaignService;
        this.lookbookService = lookbookService;
    }

    @GetMapping({"/", "/home"})
    public String home(Model model) {
        var newest = productService.shopSearch(null, null, PageRequest.of(0, 8, Sort.by("id").descending()));
        var bestSellers = productService.filter(ProductFilter.of(null, null, null, null, null, null, null, "sold"),
                PageRequest.of(0, 8)).getContent();
        var featured = productService.featuredProducts();
        if (featured.isEmpty()) {
            featured = newest.getContent().stream().limit(4).toList();
        }
        var onSale = productService.filter(
                new ProductFilter(null, null, null, null, null, null, null, "sold", true, null, null, null),
                PageRequest.of(0, 4)).getContent();

        List<Product> allShown = new ArrayList<>();
        allShown.addAll(newest.getContent());
        allShown.addAll(bestSellers);
        allShown.addAll(featured);
        allShown.addAll(onSale);

        var heroCampaign = campaignService.activeHeroCampaign().orElse(null);
        var heroSlides = campaignService.activeHeroSlides();
        var seasonalCampaigns = campaignService.activeSeasonalCampaigns();
        var lookbooks = lookbookService.listActive().stream().limit(4).toList();

        model.addAttribute("heroCampaign", heroCampaign);
        model.addAttribute("heroSlides", heroSlides);
        model.addAttribute("seasonalCampaign", seasonalCampaigns.isEmpty() ? null : seasonalCampaigns.get(0));
        model.addAttribute("lookbooks", lookbooks);
        model.addAttribute("newest", newest);
        model.addAttribute("bestSellers", bestSellers);
        model.addAttribute("featured", featured);
        model.addAttribute("onSale", onSale);
        model.addAttribute("stats", productService.cardStats(allShown));
        model.addAttribute("vouchers", voucherService.listAvailable().stream().limit(4).toList());
        return "index";
    }
}
