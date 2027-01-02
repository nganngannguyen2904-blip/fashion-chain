package com.fashionchain.controller.web.admin;

import com.fashionchain.entity.enums.Role;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.BranchService;
import com.fashionchain.service.StatsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Quản lý 3 Miền (ADMIN xem cả 3 miền; REGION_MANAGER chỉ xem miền được phân công). */
@Controller
@RequestMapping("/admin/regions")
public class RegionAdminController {

    private final BranchService branchService;
    private final StatsService statsService;

    public RegionAdminController(BranchService branchService, StatsService statsService) {
        this.branchService = branchService;
        this.statsService = statsService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserDetails actor, Model model) {
        Long restrictRegionId = actor.hasRole(Role.ADMIN) ? null : actor.regionId();
        var groups = branchService.groupedByRegion(false, restrictRegionId);
        int year = LocalDate.now().getYear();

        List<RegionSummary> summaries = new ArrayList<>();
        for (var g : groups) {
            long totalStock = 0;
            long totalOrders = 0;
            BigDecimal netRevenue = BigDecimal.ZERO;
            long activeCount = g.branches().stream().filter(b -> b.isActive()).count();
            for (var b : g.branches()) {
                var dash = statsService.buildDashboard(b.getId(), year, null, null);
                totalStock += dash.totalStock();
                totalOrders += dash.totalOrders();
                netRevenue = netRevenue.add(dash.netRevenue());
            }
            summaries.add(new RegionSummary(g.region(), g.branches(), activeCount, totalOrders, totalStock, netRevenue));
        }

        model.addAttribute("regionSummaries", summaries);
        model.addAttribute("year", year);
        return "admin/regions/list";
    }

    public record RegionSummary(
            com.fashionchain.entity.Region region,
            List<com.fashionchain.entity.StoreBranch> branches,
            long activeBranchCount,
            long totalOrders,
            long totalStock,
            BigDecimal netRevenue
    ) {}
}
