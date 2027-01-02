package com.fashionchain.controller.web.admin;

import com.fashionchain.dto.BranchForm;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.BranchService;
import com.fashionchain.service.InventoryService;
import com.fashionchain.service.StatsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** ADMIN quản lý toàn bộ 7 chi nhánh; REGION_MANAGER xem chi nhánh thuộc miền mình phụ trách. */
@Controller
@RequestMapping("/admin/branches")
public class BranchAdminController {

    private final BranchService branchService;
    private final UserRepository userRepository;
    private final InventoryService inventoryService;
    private final StatsService statsService;

    public BranchAdminController(BranchService branchService, UserRepository userRepository,
                                 InventoryService inventoryService, StatsService statsService) {
        this.branchService = branchService;
        this.userRepository = userRepository;
        this.inventoryService = inventoryService;
        this.statsService = statsService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserDetails actor, Model model) {
        Long restrictRegion = actor.hasRole(Role.REGION_MANAGER) ? actor.regionId() : null;
        model.addAttribute("regionGroups", branchService.groupedByRegion(false, restrictRegion));
        model.addAttribute("branches", restrictRegion == null ? branchService.findAll() : branchService.findByRegion(restrictRegion));
        return "admin/branches/list";
    }

    @GetMapping("/{id}")
    public String detail(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id, Model model) {
        var branch = branchService.get(id);
        branchService.requireViewAccess(actor, branch);
        int year = LocalDate.now().getYear();
        model.addAttribute("branch", branch);
        model.addAttribute("staff", userRepository.findByBranchIdAndRoleInAndEnabledTrue(
                id, List.of(Role.BRANCH_MANAGER, Role.STAFF)));
        model.addAttribute("lowStock", inventoryService.lowStockAlerts(id, 10));
        model.addAttribute("stats", statsService.buildDashboard(id, year, null, null));
        return "admin/branches/detail";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new BranchForm());
        model.addAttribute("regions", branchService.findAllRegions());
        return "admin/branches/form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public String create(@Valid @ModelAttribute("form") BranchForm form, BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("regions", branchService.findAllRegions());
            return "admin/branches/form";
        }
        try {
            branchService.create(form);
            return "redirect:/admin/branches?saved";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("regions", branchService.findAllRegions());
            return "admin/branches/form";
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", BranchForm.from(branchService.get(id)));
        model.addAttribute("branchId", id);
        model.addAttribute("regions", branchService.findAllRegions());
        return "admin/branches/form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") BranchForm form,
                         BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("branchId", id);
            model.addAttribute("regions", branchService.findAllRegions());
            return "admin/branches/form";
        }
        try {
            branchService.update(id, form);
            return "redirect:/admin/branches?saved";
        } catch (BusinessException e) {
            model.addAttribute("branchId", id);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("regions", branchService.findAllRegions());
            return "admin/branches/form";
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/active")
    public String setActive(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id,
                            @RequestParam boolean active, Model model) {
        try {
            branchService.setActive(id, active);
            return "redirect:/admin/branches?saved";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return list(actor, model);
        }
    }
}
