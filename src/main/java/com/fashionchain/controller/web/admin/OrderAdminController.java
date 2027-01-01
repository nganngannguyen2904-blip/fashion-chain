package com.fashionchain.controller.web.admin;

import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.BranchService;
import com.fashionchain.service.OrderService;
import com.fashionchain.service.PaymentService;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/** ADMIN: mọi chi nhánh; quản lý/nhân viên: chi nhánh của mình (lọc ở OrderService). */
@Controller
@RequestMapping("/admin/orders")
public class OrderAdminController {

    private final OrderService orderService;
    private final BranchService branchService;
    private final PaymentService paymentService;

    public OrderAdminController(OrderService orderService, BranchService branchService, PaymentService paymentService) {
        this.orderService = orderService;
        this.branchService = branchService;
        this.paymentService = paymentService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserDetails actor,
                       @RequestParam(required = false) Long branchId,
                       @RequestParam(required = false) OrderStatus status,
                       @RequestParam(required = false) String q,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("orders", orderService.listForStaffAdvanced(actor, branchId, status, q, from, to,
                PageRequest.of(Math.max(page, 0), 15)));
        model.addAttribute("branches", branchService.findAll());
        model.addAttribute("branchId", branchId);
        model.addAttribute("status", status);
        model.addAttribute("q", q);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("statuses", OrderStatus.values());
        return "admin/orders/list";
    }

    @GetMapping("/{id}")
    public String detail(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id, Model model) {
        model.addAttribute("order", orderService.getForStaff(actor, id));
        model.addAttribute("history", orderService.statusHistory(id));
        model.addAttribute("payments", paymentService.listByOrder(id));
        return "admin/orders/detail";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id,
                               @RequestParam OrderStatus status,
                               @RequestParam(required = false) String note,
                               @RequestParam(required = false) String trackingCode,
                               Model model) {
        try {
            orderService.updateStatus(actor, id, status, note, trackingCode);
            return "redirect:/admin/orders/" + id + "?saved";
        } catch (BusinessException e) {
            if (e.getStatus() != HttpStatus.BAD_REQUEST) throw e;
            model.addAttribute("error", e.getMessage());
            return detail(actor, id, model);
        }
    }
}
