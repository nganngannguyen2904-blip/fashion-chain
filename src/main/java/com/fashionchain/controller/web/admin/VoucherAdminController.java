package com.fashionchain.controller.web.admin;

import com.fashionchain.dto.VoucherForm;
import com.fashionchain.entity.enums.DiscountType;
import com.fashionchain.entity.enums.VoucherScope;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.service.CategoryService;
import com.fashionchain.service.ProductService;
import com.fashionchain.service.VoucherService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/vouchers")
public class VoucherAdminController {

    private final VoucherService voucherService;
    private final CategoryService categoryService;
    private final ProductService productService;

    public VoucherAdminController(VoucherService voucherService, CategoryService categoryService,
                                  ProductService productService) {
        this.voucherService = voucherService;
        this.categoryService = categoryService;
        this.productService = productService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) Boolean active,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("vouchers", voucherService.adminSearch(q, active, PageRequest.of(Math.max(page, 0), 15)));
        model.addAttribute("q", q);
        model.addAttribute("active", active);
        return "admin/vouchers/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new VoucherForm());
        return formView(model, null);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") VoucherForm form, BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            return formView(model, null);
        }
        try {
            voucherService.create(form);
            return "redirect:/admin/vouchers?saved";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return formView(model, null);
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", VoucherForm.from(voucherService.get(id)));
        return formView(model, id);
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") VoucherForm form,
                         BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            return formView(model, id);
        }
        try {
            voucherService.update(id, form);
            return "redirect:/admin/vouchers?saved";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return formView(model, id);
        }
    }

    @PostMapping("/{id}/active")
    public String setActive(@PathVariable Long id, @RequestParam boolean active) {
        voucherService.setActive(id, active);
        return "redirect:/admin/vouchers?saved";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            voucherService.delete(id);
            redirect.addAttribute("saved", "");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/vouchers";
    }

    private String formView(Model model, Long voucherId) {
        model.addAttribute("voucherId", voucherId);
        model.addAttribute("discountTypes", DiscountType.values());
        model.addAttribute("scopes", VoucherScope.values());
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("products", productService.adminSearch(null, PageRequest.of(0, 100)).getContent());
        return "admin/vouchers/form";
    }
}
