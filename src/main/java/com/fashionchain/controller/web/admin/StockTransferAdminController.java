package com.fashionchain.controller.web.admin;

import com.fashionchain.dto.TransferForm;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.entity.enums.TransferStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.ProductVariantRepository;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.BranchService;
import com.fashionchain.service.FulfillmentPolicyService;
import com.fashionchain.service.StockTransferService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin/transfers")
public class StockTransferAdminController {

    private final StockTransferService transferService;
    private final BranchService branchService;
    private final ProductVariantRepository variantRepository;
    private final FulfillmentPolicyService fulfillmentPolicyService;

    public StockTransferAdminController(StockTransferService transferService, BranchService branchService,
                                        ProductVariantRepository variantRepository,
                                        FulfillmentPolicyService fulfillmentPolicyService) {
        this.transferService = transferService;
        this.branchService = branchService;
        this.variantRepository = variantRepository;
        this.fulfillmentPolicyService = fulfillmentPolicyService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserDetails actor,
                       @RequestParam(required = false) Long branchId,
                       @RequestParam(required = false) TransferStatus status,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("transfers", transferService.list(actor, branchId, status, PageRequest.of(Math.max(page, 0), 15)));
        model.addAttribute("branches", branchService.findAll());
        model.addAttribute("branchId", actor.hasRole(Role.ADMIN) ? branchId : actor.branchId());
        model.addAttribute("status", status);
        model.addAttribute("statuses", TransferStatus.values());
        return "admin/transfers/list";
    }

    @GetMapping("/find-source")
    public String findSource(@AuthenticationPrincipal AppUserDetails actor,
                             @RequestParam(required = false) Long targetBranchId,
                             @RequestParam(required = false) Long variantId,
                             @RequestParam(defaultValue = "1") int quantity,
                             @RequestParam(required = false) Long orderId,
                             Model model) {
        Long effectiveTarget = actor.hasRole(Role.BRANCH_MANAGER) ? actor.branchId() : targetBranchId;
        model.addAttribute("branches", branchService.findActive());
        model.addAttribute("variants", variantRepository.findAllActiveWithProduct());
        model.addAttribute("policy", fulfillmentPolicyService.getPolicy());
        model.addAttribute("targetBranchId", effectiveTarget);
        model.addAttribute("variantId", variantId);
        model.addAttribute("quantity", Math.max(1, quantity));
        model.addAttribute("orderId", orderId);
        if (effectiveTarget != null && variantId != null) {
            model.addAttribute("candidates", fulfillmentPolicyService.findCandidates(effectiveTarget, variantId, quantity));
        }
        return "admin/transfers/find-source";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/policy")
    public String policyForm(Model model) {
        model.addAttribute("policy", fulfillmentPolicyService.getPolicy());
        return "admin/transfers/policy";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/policy")
    public String savePolicy(@RequestParam BigDecimal maxDistanceKm,
                             @RequestParam int maxTransitMinutes,
                             @RequestParam(required = false) BigDecimal maxTransferCost,
                             @RequestParam(defaultValue = "false") boolean requireSameZone,
                             @RequestParam(defaultValue = "false") boolean allowCrossRegionException,
                             @RequestParam(required = false) BigDecimal avgSpeedKmh,
                             RedirectAttributes redirect) {
        try {
            fulfillmentPolicyService.updatePolicy(maxDistanceKm, maxTransitMinutes, maxTransferCost,
                    requireSameZone, allowCrossRegionException, avgSpeedKmh);
            redirect.addFlashAttribute("toast", "Đã cập nhật chính sách khoảng cách & thời gian điều chuyển.");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/transfers/policy";
    }

    @GetMapping("/new")
    public String createForm(@AuthenticationPrincipal AppUserDetails actor,
                             @RequestParam(required = false) Long sourceBranchId,
                             @RequestParam(required = false) Long targetBranchId,
                             @RequestParam(required = false) Long variantId,
                             @RequestParam(required = false) Integer quantity,
                             Model model) {
        TransferForm form = new TransferForm();
        if (actor.hasRole(Role.ADMIN)) {
            if (sourceBranchId != null) form.setSourceBranchId(sourceBranchId);
        } else {
            form.setSourceBranchId(actor.branchId());
        }
        if (targetBranchId != null) form.setTargetBranchId(targetBranchId);
        if (variantId != null) form.setVariantId(variantId);
        if (quantity != null && quantity > 0) form.setQuantity(quantity);
        model.addAttribute("form", form);
        return formView(model);
    }

    @PostMapping
    public String create(@AuthenticationPrincipal AppUserDetails actor,
                         @Valid @ModelAttribute("form") TransferForm form,
                         BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            return formView(model);
        }
        try {
            var created = transferService.create(actor, form);
            return "redirect:/admin/transfers/" + created.getId() + "?saved";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return formView(model);
        }
    }

    @GetMapping("/{id}")
    public String detail(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id, Model model) {
        model.addAttribute("transfer", transferService.getDetail(actor, id));
        return "admin/transfers/detail";
    }

    @PostMapping("/{id}/submit")
    public String submit(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id, RedirectAttributes redirect) {
        return runAction(() -> transferService.submit(actor, id), id, redirect);
    }

    @PostMapping("/{id}/approve")
    public String approve(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id, RedirectAttributes redirect) {
        return runAction(() -> transferService.approve(actor, id), id, redirect);
    }

    @PostMapping("/{id}/reject")
    public String reject(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id,
                         @RequestParam(required = false) String reason, RedirectAttributes redirect) {
        return runAction(() -> transferService.reject(actor, id, reason), id, redirect);
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id, RedirectAttributes redirect) {
        return runAction(() -> transferService.cancel(actor, id), id, redirect);
    }

    @PostMapping("/{id}/dispatch")
    public String dispatch(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id, RedirectAttributes redirect) {
        return runAction(() -> transferService.dispatch(actor, id), id, redirect);
    }

    @PostMapping("/{id}/receive")
    public String receive(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id,
                          @RequestParam Map<String, String> allParams,
                          @RequestParam(required = false) String discrepancyNote,
                          RedirectAttributes redirect) {
        Map<Long, Integer> received = new HashMap<>();
        allParams.forEach((k, v) -> {
            if (k.startsWith("received_") && v != null && v.matches("\\d+")) {
                received.put(Long.valueOf(k.substring("received_".length())), Integer.valueOf(v));
            }
        });
        return runAction(() -> transferService.receive(actor, id, received, discrepancyNote), id, redirect);
    }

    private String runAction(Runnable action, Long id, RedirectAttributes redirect) {
        try {
            action.run();
            redirect.addAttribute("saved", "");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/transfers/" + id;
    }

    private String formView(Model model) {
        model.addAttribute("branches", branchService.findActive());
        model.addAttribute("variants", variantRepository.findAllActiveWithProduct());
        return "admin/transfers/form";
    }
}
