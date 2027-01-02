package com.fashionchain.controller.web.admin;

import com.fashionchain.dto.ProductForm;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.enums.ProductGender;
import com.fashionchain.entity.enums.ProductStyle;
import com.fashionchain.entity.enums.SizeGuideType;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.service.CategoryService;
import com.fashionchain.service.ImageService;
import com.fashionchain.service.ProductColorService;
import com.fashionchain.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Chỉ ADMIN (SecurityConfig): quản lý sản phẩm & bộ hình ảnh động theo từng màu sắc. */
@Controller
@RequestMapping("/admin/products")
public class ProductAdminController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ProductColorService productColorService;
    private final ImageService imageService;

    public ProductAdminController(ProductService productService, CategoryService categoryService,
                                  ProductColorService productColorService, ImageService imageService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.productColorService = productColorService;
        this.imageService = imageService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) Boolean active,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        var products = productService.adminSearch(q, categoryId, active,
                PageRequest.of(Math.max(page, 0), 15, Sort.by(Sort.Direction.DESC, "id")));
        model.addAttribute("products", products);
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("q", q);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("active", active);
        return "admin/products/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new ProductForm());
        return formView(model, null);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") ProductForm form, BindingResult binding,
                         @RequestParam(required = false) MultipartFile image,
                         @RequestParam(required = false) MultipartFile backImage, Model model) {
        if (binding.hasErrors()) {
            return formView(model, null);
        }
        try {
            productService.create(form, image, backImage);
            return "redirect:/admin/products?saved";
        } catch (BusinessException e) {
            if (e.getStatus() != HttpStatus.BAD_REQUEST) throw e;
            model.addAttribute("error", e.getMessage());
            return formView(model, null);
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", ProductForm.from(productService.getForEdit(id)));
        return formView(model, id);
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") ProductForm form, BindingResult binding,
                         @RequestParam(required = false) MultipartFile image,
                         @RequestParam(required = false) MultipartFile backImage, Model model) {
        if (binding.hasErrors()) {
            return formView(model, id);
        }
        try {
            productService.update(id, form, image, backImage);
            return "redirect:/admin/products/" + id + "/edit?saved";
        } catch (BusinessException e) {
            if (e.getStatus() != HttpStatus.BAD_REQUEST) throw e;
            model.addAttribute("error", e.getMessage());
            return formView(model, id);
        }
    }

    /** Upload nhiều ảnh cho một màu cụ thể của sản phẩm (Cloudinary hoặc lưu cục bộ khi dev). */
    @PostMapping("/{id}/colors/{colorId}/images")
    public String uploadColorImages(@PathVariable Long id, @PathVariable Long colorId,
                                    @RequestParam("files") MultipartFile[] files,
                                    RedirectAttributes redirect) {
        try {
            var saved = productColorService.uploadColorImages(id, colorId, files);
            String storage = imageService.isConfigured() ? "Cloudinary" : "máy chủ cục bộ";
            redirect.addFlashAttribute("toast", "Đã tải " + saved.size() + " ảnh lên " + storage + " cho màu đã chọn.");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("colorUploadError", e.getMessage());
            redirect.addFlashAttribute("colorErrorId", colorId);
        }
        return "redirect:/admin/products/" + id + "/edit#color-" + colorId;
    }

    /** Thêm nhanh ảnh màu bằng URL hợp lệ. */
    @PostMapping("/{id}/colors/{colorId}/images/url")
    public String addColorImageUrl(@PathVariable Long id, @PathVariable Long colorId,
                                   @RequestParam String imageUrl,
                                   RedirectAttributes redirect) {
        try {
            productColorService.addColorImageByUrl(id, colorId, imageUrl);
            redirect.addFlashAttribute("toast", "Đã thêm hình ảnh cho màu đã chọn.");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("colorUploadError", e.getMessage());
            redirect.addFlashAttribute("colorErrorId", colorId);
        }
        return "redirect:/admin/products/" + id + "/edit#color-" + colorId;
    }

    @PostMapping("/{id}/colors/{colorId}/images/{imageId}/primary")
    public String setColorPrimary(@PathVariable Long id, @PathVariable Long colorId, @PathVariable Long imageId,
                                  RedirectAttributes redirect) {
        productColorService.setColorPrimaryImage(id, colorId, imageId);
        redirect.addFlashAttribute("toast", "Đã cập nhật ảnh đại diện của màu.");
        return "redirect:/admin/products/" + id + "/edit#color-" + colorId;
    }

    @PostMapping("/{id}/colors/{colorId}/images/{imageId}/order")
    public String updateColorImageOrder(@PathVariable Long id, @PathVariable Long colorId,
                                        @PathVariable Long imageId, @RequestParam int sortOrder,
                                        RedirectAttributes redirect) {
        try {
            productColorService.updateImageSortOrder(id, imageId, sortOrder);
            redirect.addFlashAttribute("toast", "Đã cập nhật thứ tự hiển thị ảnh.");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("colorUploadError", e.getMessage());
            redirect.addFlashAttribute("colorErrorId", colorId);
        }
        return "redirect:/admin/products/" + id + "/edit#color-" + colorId;
    }

    @PostMapping("/{id}/colors/{colorId}/images/{imageId}/delete")
    public String deleteColorImage(@PathVariable Long id, @PathVariable Long colorId, @PathVariable Long imageId,
                                   RedirectAttributes redirect) {
        productColorService.deleteColorImage(id, colorId, imageId);
        redirect.addFlashAttribute("toast", "Đã xóa ảnh màu.");
        return "redirect:/admin/products/" + id + "/edit#color-" + colorId;
    }

    @PostMapping("/{id}/colors/{colorId}/hex")
    public String updateColorHex(@PathVariable Long id, @PathVariable Long colorId,
                                 @RequestParam(required = false) String hexCode,
                                 RedirectAttributes redirect) {
        try {
            productColorService.updateColorHex(id, colorId, hexCode);
            redirect.addFlashAttribute("toast", "Đã cập nhật mã màu HEX.");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("colorUploadError", e.getMessage());
            redirect.addFlashAttribute("colorErrorId", colorId);
        }
        return "redirect:/admin/products/" + id + "/edit#color-" + colorId;
    }

    @PostMapping("/{id}/images")
    public String uploadGallery(@PathVariable Long id,
                                @RequestParam("galleryFiles") MultipartFile[] files,
                                @RequestParam(required = false) String color,
                                RedirectAttributes redirect) {
        try {
            productService.addGalleryImages(id, files, color);
            redirect.addAttribute("saved", "");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("galleryError", e.getMessage());
        }
        return "redirect:/admin/products/" + id + "/edit#gallery";
    }

    @PostMapping("/{id}/images/{imageId}/primary")
    public String setPrimaryImage(@PathVariable Long id, @PathVariable Long imageId) {
        productService.setPrimaryImage(id, imageId);
        return "redirect:/admin/products/" + id + "/edit?saved#gallery";
    }

    @PostMapping("/{id}/images/{imageId}/delete")
    public String deleteGalleryImage(@PathVariable Long id, @PathVariable Long imageId) {
        productService.deleteGalleryImage(id, imageId);
        return "redirect:/admin/products/" + id + "/edit?saved#gallery";
    }

    @PostMapping("/{id}/active")
    public String setActive(@PathVariable Long id, @RequestParam boolean active) {
        productService.setActive(id, active);
        return "redirect:/admin/products?saved";
    }

    private String formView(Model model, Long id) {
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("sizeGuideTypes", SizeGuideType.values());
        model.addAttribute("productStyles", ProductStyle.values());
        model.addAttribute("productGenders", ProductGender.values());
        model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
        if (id != null) {
            Product product = productService.getForEdit(id);
            model.addAttribute("product", product);
            model.addAttribute("images", productService.listGeneralImages(id));
            model.addAttribute("colorMedia", productColorService.buildProductMedia(product));
        }
        return "admin/products/form";
    }
}
