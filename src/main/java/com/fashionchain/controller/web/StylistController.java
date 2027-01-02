package com.fashionchain.controller.web;

import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.repository.StoreBranchRepository;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.StylistService;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/stylist")
public class StylistController {

    private final StylistService stylistService;
    private final StoreBranchRepository branchRepository;
    private final ProductRepository productRepository;

    public StylistController(StylistService stylistService,
                             StoreBranchRepository branchRepository,
                             ProductRepository productRepository) {
        this.stylistService = stylistService;
        this.branchRepository = branchRepository;
        this.productRepository = productRepository;
    }

    @GetMapping
    public String page(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("branches", branchRepository.findByActiveTrueOrderByIdAsc());
        model.addAttribute("slots", StylistService.ALLOWED_SLOTS);
        model.addAttribute("topics", StylistService.TOPICS);
        model.addAttribute("products", productRepository.findByActiveTrueOrderByIdDesc(PageRequest.of(0, 20)).getContent());
        model.addAttribute("minDate", LocalDate.now());
        if (me != null) {
            model.addAttribute("appointments", stylistService.listForCustomer(me.id()));
        }
        return "experience/stylist";
    }

    @PostMapping("/book")
    public String book(@AuthenticationPrincipal AppUserDetails me,
                       @RequestParam Long branchId,
                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate appointmentDate,
                       @RequestParam String timeSlot,
                       @RequestParam String topic,
                       @RequestParam(required = false) Long productId,
                       @RequestParam(required = false) String notes,
                       RedirectAttributes ra) {
        try {
            var appt = stylistService.book(me.id(), branchId, appointmentDate, timeSlot, topic, productId, notes);
            ra.addFlashAttribute("toast", "Đã đặt lịch tư vấn " + appt.getCode() + " thành công!");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/stylist";
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@AuthenticationPrincipal AppUserDetails me,
                         @PathVariable Long id,
                         RedirectAttributes ra) {
        try {
            stylistService.cancelByCustomer(me.id(), id);
            ra.addFlashAttribute("toast", "Đã hủy lịch hẹn tư vấn");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/stylist";
    }
}
