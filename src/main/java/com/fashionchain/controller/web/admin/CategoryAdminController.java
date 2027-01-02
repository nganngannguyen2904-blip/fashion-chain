package com.fashionchain.controller.web.admin;

import com.fashionchain.dto.CategoryForm;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

/** Chỉ ADMIN (SecurityConfig). */
@Controller
@RequestMapping("/admin/categories")
public class CategoryAdminController {

    private final CategoryService categoryService;

    public CategoryAdminController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public String list(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new CategoryForm());
        }
        model.addAttribute("categories", categoryService.findAll());
        return "admin/categories/list";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") CategoryForm form, BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            return list(model);
        }
        categoryService.create(form.getName(), form.getDescription());
        return "redirect:/admin/categories?saved";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        var c = categoryService.get(id);
        CategoryForm form = new CategoryForm();
        form.setName(c.getName());
        form.setDescription(c.getDescription());
        model.addAttribute("form", form);
        model.addAttribute("categoryId", id);
        return "admin/categories/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") CategoryForm form,
                         BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("categoryId", id);
            return "admin/categories/form";
        }
        categoryService.update(id, form.getName(), form.getDescription());
        return "redirect:/admin/categories?saved";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, Model model) {
        try {
            categoryService.delete(id);
            return "redirect:/admin/categories?saved";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return list(model);
        }
    }
}
