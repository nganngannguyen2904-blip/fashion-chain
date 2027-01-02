package com.fashionchain.controller.web.admin;

import com.fashionchain.entity.enums.StylistAppointmentStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.StoreBranchRepository;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.StylistService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/stylist")
public class StylistAdminController {

    private final StylistService stylistService;
    private final StoreBranchRepository branchRepository;

    public StylistAdminController(StylistService stylistService, StoreBranchRepository branchRepository) {
        this.stylistService = stylistService;
        this.branchRepository = branchRepository;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserDetails actor,
                       @RequestParam(required = false) Long branchId,
                       Model model) {
        model.addAttribute("appointments", stylistService.listForStaff(actor, branchId));
        model.addAttribute("branches", branchRepository.findAllByOrderByIdAsc());
        model.addAttribute("selectedBranchId", branchId);
        model.addAttribute("statuses", StylistAppointmentStatus.values());
        return "admin/stylist/list";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@AuthenticationPrincipal AppUserDetails actor,
                               @PathVariable Long id,
                               @RequestParam StylistAppointmentStatus status,
                               @RequestParam(required = false) String staffNotes,
                               RedirectAttributes ra) {
        try {
            stylistService.updateStatusByStaff(actor, id, status, staffNotes);
            ra.addFlashAttribute("toast", "Đã cập nhật trạng thái lịch hẹn Stylist");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/stylist";
    }
}
