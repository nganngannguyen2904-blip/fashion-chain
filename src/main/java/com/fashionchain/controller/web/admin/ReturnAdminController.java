package com.fashionchain.controller.web.admin;

import com.fashionchain.entity.enums.ReturnStatus;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.BranchService;
import com.fashionchain.service.ReturnService;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/returns")
public class ReturnAdminController {

    private final ReturnService returnService;
    private final BranchService branchService;

    public ReturnAdminController(ReturnService returnService, BranchService branchService) {
        this.returnService = returnService;
        this.branchService = branchService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserDetails actor,
                       @RequestParam(required = false) Long branchId,
                       @RequestParam(required = false) ReturnStatus status,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("returns", returnService.listForStaff(actor, branchId, status, PageRequest.of(Math.max(page, 0), 15)));
        model.addAttribute("branches", branchService.findAll());
        model.addAttribute("branchId", actor.hasRole(Role.ADMIN) ? branchId : actor.branchId());
        model.addAttribute("status", status);
        model.addAttribute("statuses", ReturnStatus.values());
        return "admin/returns/list";
    }

    @GetMapping("/{id}")
    public String detail(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id, Model model) {
        model.addAttribute("ret", returnService.getForStaff(actor, id));
        return "admin/returns/detail";
    }

    @PostMapping("/{id}/approve")
    public String approve(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id,
                          @RequestParam(required = false) String note, RedirectAttributes redirect) {
        return run(() -> returnService.approve(actor, id, note), id, redirect);
    }

    @PostMapping("/{id}/reject")
    public String reject(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id,
                         @RequestParam(required = false) String note, RedirectAttributes redirect) {
        return run(() -> returnService.reject(actor, id, note), id, redirect);
    }

    @PostMapping("/{id}/received")
    public String received(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id,
                           @RequestParam(required = false) String note, RedirectAttributes redirect) {
        return run(() -> returnService.confirmReceived(actor, id, note), id, redirect);
    }

    @PostMapping("/{id}/restock")
    public String restock(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id, RedirectAttributes redirect) {
        return run(() -> returnService.confirmRestock(actor, id), id, redirect);
    }

    @PostMapping("/{id}/refund")
    public String refund(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id,
                         @RequestParam(required = false) String note, RedirectAttributes redirect) {
        return run(() -> returnService.confirmRefund(actor, id, note), id, redirect);
    }

    private String run(Runnable action, Long id, RedirectAttributes redirect) {
        try {
            action.run();
            redirect.addAttribute("saved", "");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/returns/" + id;
    }
}
