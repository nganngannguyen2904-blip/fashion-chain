package com.fashionchain.controller.web.admin;

import com.fashionchain.entity.StoreBranch;
import com.fashionchain.entity.enums.InventoryTransactionType;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.security.BranchScope;
import com.fashionchain.service.BranchService;
import com.fashionchain.service.InventoryService;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** ADMIN xem/sửa mọi chi nhánh (hoặc toàn chuỗi); quản lý sửa chi nhánh mình; nhân viên chỉ xem chi nhánh mình. */
@Controller
@RequestMapping("/admin/inventory")
public class InventoryAdminController {

    private final InventoryService inventoryService;
    private final BranchService branchService;

    public InventoryAdminController(InventoryService inventoryService, BranchService branchService) {
        this.inventoryService = inventoryService;
        this.branchService = branchService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserDetails actor,
                       @RequestParam(required = false) Long branchId,
                       @RequestParam(required = false) String q,
                       @RequestParam(required = false, defaultValue = "ALL") String stockFilter,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        List<StoreBranch> branches = branchService.findAll();
        // ADMIN: branchId=0 nghĩa là xem toàn chuỗi; null mặc định chi nhánh đầu tiên (tương thích test cũ)
        Long viewBranchId;
        if (actor.hasRole(Role.ADMIN)) {
            viewBranchId = (branchId != null && branchId == 0L) ? null
                    : (branchId != null ? branchId : (branches.isEmpty() ? null : branches.get(0).getId()));
        } else {
            viewBranchId = actor.branchId();
        }
        model.addAttribute("branches", branches);
        model.addAttribute("branchId", viewBranchId == null ? 0L : viewBranchId);
        model.addAttribute("q", q);
        model.addAttribute("stockFilter", stockFilter);
        model.addAttribute("canEdit", actor.hasRole(Role.ADMIN) || BranchScope.canManage(actor, viewBranchId));
        model.addAttribute("rows", inventoryService.searchAdvanced(viewBranchId, q, stockFilter, PageRequest.of(Math.max(page, 0), 20)));
        return "admin/inventory/list";
    }

    @PostMapping
    public String update(@AuthenticationPrincipal AppUserDetails actor,
                         @RequestParam Long branchId, @RequestParam Long variantId, @RequestParam int quantity,
                         @RequestParam(required = false) Integer threshold,
                         @RequestParam(required = false) String reason,
                         @RequestParam(required = false) String q,
                         @RequestParam(required = false) String stockFilter,
                         @RequestParam(defaultValue = "0") int page,
                         RedirectAttributes redirect) {
        inventoryService.setQuantity(actor, branchId, variantId, quantity, threshold, reason);
        redirect.addAttribute("branchId", branchId);
        redirect.addAttribute("page", page);
        if (q != null && !q.isBlank()) redirect.addAttribute("q", q);
        if (stockFilter != null && !stockFilter.isBlank()) redirect.addAttribute("stockFilter", stockFilter);
        redirect.addAttribute("saved", "");
        return "redirect:/admin/inventory";
    }

    @PostMapping("/adjust")
    public String adjust(@AuthenticationPrincipal AppUserDetails actor,
                         @RequestParam Long branchId, @RequestParam Long variantId,
                         @RequestParam int delta,
                         @RequestParam InventoryTransactionType type,
                         @RequestParam(required = false) String reason,
                         RedirectAttributes redirect) {
        try {
            int signedDelta = (type == InventoryTransactionType.EXPORT && delta > 0) ? -delta : delta;
            inventoryService.adjust(actor, branchId, variantId, signedDelta, type, reason);
            redirect.addAttribute("saved", "");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        redirect.addAttribute("branchId", branchId);
        return "redirect:/admin/inventory";
    }

    @GetMapping("/transactions")
    public String transactions(@AuthenticationPrincipal AppUserDetails actor,
                               @RequestParam(required = false) Long branchId,
                               @RequestParam(required = false) InventoryTransactionType type,
                               @RequestParam(required = false) String q,
                               @RequestParam(defaultValue = "0") int page, Model model) {
        Long scope = actor.hasRole(Role.ADMIN) ? branchId : actor.branchId();
        model.addAttribute("transactions", inventoryService.listTransactions(scope, type, q, PageRequest.of(Math.max(page, 0), 25)));
        model.addAttribute("branches", branchService.findAll());
        model.addAttribute("branchId", scope);
        model.addAttribute("type", type);
        model.addAttribute("types", InventoryTransactionType.values());
        model.addAttribute("q", q);
        return "admin/inventory/transactions";
    }
}
