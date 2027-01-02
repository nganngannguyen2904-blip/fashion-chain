package com.fashionchain.controller.web.admin;

import com.fashionchain.entity.enums.ReviewStatus;
import com.fashionchain.service.ReviewService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/reviews")
public class ReviewAdminController {

    private final ReviewService reviewService;

    public ReviewAdminController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) ReviewStatus status,
                       @RequestParam(required = false) Integer rating,
                       @RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("reviews", reviewService.adminSearch(status, rating, q, PageRequest.of(Math.max(page, 0), 15)));
        model.addAttribute("status", status);
        model.addAttribute("rating", rating);
        model.addAttribute("q", q);
        model.addAttribute("statuses", ReviewStatus.values());
        return "admin/reviews/list";
    }

    @PostMapping("/{id}/moderate")
    public String moderate(@PathVariable Long id,
                           @RequestParam(required = false) ReviewStatus status,
                           @RequestParam(required = false) String adminReply) {
        reviewService.moderate(id, status, adminReply);
        return "redirect:/admin/reviews?saved";
    }
}
