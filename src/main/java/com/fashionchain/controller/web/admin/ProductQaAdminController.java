package com.fashionchain.controller.web.admin;

import com.fashionchain.entity.enums.QuestionStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.ProductQaService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/qa")
public class ProductQaAdminController {

    private final ProductQaService qaService;

    public ProductQaAdminController(ProductQaService qaService) {
        this.qaService = qaService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) QuestionStatus status, Model model) {
        model.addAttribute("questions", qaService.listForAdmin(status));
        model.addAttribute("selectedStatus", status);
        model.addAttribute("statuses", QuestionStatus.values());
        return "admin/qa/list";
    }

    @PostMapping("/{id}/answer")
    public String answer(@AuthenticationPrincipal AppUserDetails actor,
                         @PathVariable Long id,
                         @RequestParam String answer,
                         RedirectAttributes ra) {
        try {
            qaService.answer(actor.id(), id, answer);
            ra.addFlashAttribute("toast", "Đã trả lời câu hỏi và gửi thông báo tới khách hàng");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/qa";
    }

    @PostMapping("/{id}/moderate")
    public String moderate(@PathVariable Long id,
                           @RequestParam QuestionStatus status,
                           RedirectAttributes ra) {
        try {
            qaService.moderate(id, status);
            ra.addFlashAttribute("toast", "Đã cập nhật trạng thái câu hỏi");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/qa";
    }
}
