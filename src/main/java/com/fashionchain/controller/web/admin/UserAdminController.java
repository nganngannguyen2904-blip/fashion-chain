package com.fashionchain.controller.web.admin;

import com.fashionchain.dto.UserForm;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.OrderRepository;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.BranchService;
import com.fashionchain.service.OrderService;
import com.fashionchain.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Quản lý tài khoản/nhân viên (ADMIN quản lý toàn bộ; BRANCH_MANAGER quản lý nhân viên chi nhánh qua /admin/staff). */
@Controller
public class UserAdminController {

    private final UserService userService;
    private final BranchService branchService;
    private final OrderService orderService;
    private final OrderRepository orderRepository;

    public UserAdminController(UserService userService, BranchService branchService,
                               OrderService orderService, OrderRepository orderRepository) {
        this.userService = userService;
        this.branchService = branchService;
        this.orderService = orderService;
        this.orderRepository = orderRepository;
    }

    @GetMapping({"/admin/users", "/admin/staff"})
    public String list(@AuthenticationPrincipal AppUserDetails actor,
                       @RequestParam(required = false) Role role,
                       @RequestParam(required = false) Long branchId,
                       @RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("users", userService.searchUsers(actor, role, branchId, q, PageRequest.of(Math.max(page, 0), 15)));
        model.addAttribute("branches", branchService.findAll());
        model.addAttribute("roles", actor.hasRole(Role.ADMIN) ? Role.values() : new Role[]{Role.STAFF});
        model.addAttribute("role", role);
        model.addAttribute("branchId", actor.hasRole(Role.ADMIN) ? branchId : actor.branchId());
        model.addAttribute("q", q);
        model.addAttribute("basePath", actor.hasRole(Role.ADMIN) ? "/admin/users" : "/admin/staff");
        return "admin/users/list";
    }

    @GetMapping({"/admin/users/new", "/admin/staff/new"})
    public String createForm(@AuthenticationPrincipal AppUserDetails actor, Model model) {
        UserForm form = new UserForm();
        if (actor.hasRole(Role.BRANCH_MANAGER)) {
            form.setRole(Role.STAFF);
            form.setBranchId(actor.branchId());
        }
        model.addAttribute("form", form);
        return formView(actor, model, null);
    }

    @PostMapping({"/admin/users", "/admin/staff"})
    public String create(@AuthenticationPrincipal AppUserDetails actor,
                         @Valid @ModelAttribute("form") UserForm form,
                         BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            return formView(actor, model, null);
        }
        try {
            userService.createByAdmin(actor, form);
            return "redirect:" + (actor.hasRole(Role.ADMIN) ? "/admin/users?saved" : "/admin/staff?saved");
        } catch (BusinessException e) {
            if (e.getStatus() != HttpStatus.BAD_REQUEST) throw e;
            model.addAttribute("error", e.getMessage());
            return formView(actor, model, null);
        }
    }

    @GetMapping({"/admin/users/{id}/edit", "/admin/staff/{id}/edit"})
    public String editForm(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id, Model model) {
        User target = userService.get(id);
        model.addAttribute("form", UserForm.from(target));
        model.addAttribute("targetUser", target);
        return formView(actor, model, id);
    }

    @PostMapping({"/admin/users/{id}", "/admin/staff/{id}"})
    public String update(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id,
                         @Valid @ModelAttribute("form") UserForm form,
                         BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("targetUser", userService.get(id));
            return formView(actor, model, id);
        }
        try {
            userService.updateByAdmin(actor, id, form);
            return "redirect:" + (actor.hasRole(Role.ADMIN) ? "/admin/users?saved" : "/admin/staff?saved");
        } catch (BusinessException e) {
            if (e.getStatus() != HttpStatus.BAD_REQUEST) throw e;
            model.addAttribute("error", e.getMessage());
            model.addAttribute("targetUser", userService.get(id));
            return formView(actor, model, id);
        }
    }

    @PostMapping({"/admin/users/{id}/enabled", "/admin/staff/{id}/enabled"})
    public String setEnabled(@AuthenticationPrincipal AppUserDetails actor,
                             @PathVariable Long id,
                             @RequestParam boolean enabled,
                             RedirectAttributes redirect) {
        try {
            userService.setEnabled(actor, id, enabled);
            redirect.addAttribute("saved", "");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + (actor.hasRole(Role.ADMIN) ? "/admin/users" : "/admin/staff");
    }

    @GetMapping("/admin/customers")
    public String customers(@RequestParam(required = false) String q,
                            @RequestParam(defaultValue = "0") int page, Model model) {
        Page<User> customers = userService.searchCustomers(q, PageRequest.of(Math.max(page, 0), 15));
        model.addAttribute("customers", customers);
        model.addAttribute("summaries", userService.customerSummaries(customers.getContent()));
        model.addAttribute("q", q);
        return "admin/customers/list";
    }

    @GetMapping("/admin/customers/{id}")
    public String customerDetail(@PathVariable Long id, Model model) {
        User customer = userService.get(id);
        model.addAttribute("customer", customer);
        model.addAttribute("summary", userService.customerSummaries(List.of(customer))
                .getOrDefault(id, UserService.CustomerSummary.EMPTY));
        model.addAttribute("orders", orderService.listForCustomer(id, PageRequest.of(0, 20)));
        model.addAttribute("topProducts", orderRepository.topProductsForCustomer(id, PageRequest.of(0, 5)));
        return "admin/customers/detail";
    }

    private String formView(AppUserDetails actor, Model model, Long userId) {
        model.addAttribute("userId", userId);
        model.addAttribute("branches", branchService.findAll());
        model.addAttribute("roles", actor.hasRole(Role.ADMIN) ? Role.values() : new Role[]{Role.STAFF});
        model.addAttribute("basePath", actor.hasRole(Role.ADMIN) ? "/admin/users" : "/admin/staff");
        return "admin/users/form";
    }
}
