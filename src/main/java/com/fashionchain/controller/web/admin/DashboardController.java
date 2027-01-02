package com.fashionchain.controller.web.admin;

import com.fashionchain.dto.DashboardData;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.BranchService;
import com.fashionchain.service.StatsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Tổng quan theo vai trò: ADMIN toàn chuỗi, BRANCH_MANAGER chi nhánh phụ trách, STAFF tác vụ vận hành. */
@Controller
public class DashboardController {

    private final StatsService statsService;
    private final BranchService branchService;

    public DashboardController(StatsService statsService, BranchService branchService) {
        this.statsService = statsService;
        this.branchService = branchService;
    }

    @GetMapping("/admin")
    public String dashboard(@AuthenticationPrincipal AppUserDetails actor,
                            @RequestParam(required = false) Integer year,
                            @RequestParam(required = false) Long branchId,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                            Model model) {
        int y = year != null ? year : LocalDate.now().getYear();
        Long scopeBranchId = actor.hasRole(Role.ADMIN) ? branchId : actor.branchId();

        DashboardData data = statsService.buildDashboard(scopeBranchId, y, from, to);

        model.addAttribute("year", y);
        model.addAttribute("branchId", scopeBranchId);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("branches", branchService.findAll());
        model.addAttribute("data", data);
        // Giữ các biến cũ để tương thích ngược với mọi template/test hiện có
        model.addAttribute("monthly", data.monthlyRevenue());
        model.addAttribute("byBranch", data.branchRevenues());
        model.addAttribute("yearRevenue", data.monthlyRevenue().stream().reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("statusCounts", data.statusCounts());
        return "admin/dashboard";
    }
}
