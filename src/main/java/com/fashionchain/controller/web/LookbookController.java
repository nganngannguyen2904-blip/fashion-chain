package com.fashionchain.controller.web;

import com.fashionchain.entity.Lookbook;
import com.fashionchain.service.BranchService;
import com.fashionchain.service.LookbookService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@Controller
public class LookbookController {

    private final LookbookService lookbookService;
    private final BranchService branchService;

    public LookbookController(LookbookService lookbookService, BranchService branchService) {
        this.lookbookService = lookbookService;
        this.branchService = branchService;
    }

    @GetMapping("/lookbook")
    public String index(Model model) {
        List<Lookbook> lookbooks = lookbookService.listActive();
        model.addAttribute("lookbooks", lookbooks);
        return "lookbook/index";
    }

    @GetMapping("/lookbook/{slug}")
    public String detail(@PathVariable String slug, Model model) {
        Lookbook lookbook = lookbookService.getActiveBySlug(slug);
        var entries = lookbookService.buildShopTheLook(lookbook);
        var others = lookbookService.listActive().stream()
                .filter(l -> !l.getId().equals(lookbook.getId()))
                .limit(3)
                .toList();
        model.addAttribute("lookbook", lookbook);
        model.addAttribute("entries", entries);
        model.addAttribute("branches", branchService.findActive());
        model.addAttribute("otherLookbooks", others);
        return "lookbook/detail";
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("branches", branchService.findActive());
        return "shop/about";
    }
}
