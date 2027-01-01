package com.fashionchain.controller.web.admin;

import com.fashionchain.dto.CampaignForm;
import com.fashionchain.dto.LookbookForm;
import com.fashionchain.entity.enums.CampaignType;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.service.CampaignService;
import com.fashionchain.service.ImageService;
import com.fashionchain.service.LookbookService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CampaignAdminController {

    private final CampaignService campaignService;
    private final LookbookService lookbookService;
    private final ProductRepository productRepository;
    private final ImageService imageService;

    public CampaignAdminController(CampaignService campaignService,
                                   LookbookService lookbookService,
                                   ProductRepository productRepository,
                                   ImageService imageService) {
        this.campaignService = campaignService;
        this.lookbookService = lookbookService;
        this.productRepository = productRepository;
        this.imageService = imageService;
    }

    @GetMapping("/admin/campaigns")
    public String list(Model model) {
        model.addAttribute("campaigns", campaignService.findAll());
        model.addAttribute("lookbooks", lookbookService.findAllAdmin());
        model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
        return "admin/campaigns/list";
    }

    @GetMapping("/admin/campaigns/new")
    public String createCampaignForm(Model model) {
        model.addAttribute("form", new CampaignForm());
        model.addAttribute("campaignTypes", CampaignType.values());
        model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
        return "admin/campaigns/form";
    }

    @PostMapping("/admin/campaigns")
    public String createCampaign(@Valid @ModelAttribute("form") CampaignForm form,
                                 BindingResult binding,
                                 @RequestParam(required = false) MultipartFile videoFile,
                                 @RequestParam(required = false) MultipartFile posterFile,
                                 @RequestParam(required = false) MultipartFile bannerFile,
                                 Model model,
                                 RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("campaignTypes", CampaignType.values());
            model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
            return "admin/campaigns/form";
        }
        try {
            campaignService.create(form, videoFile, posterFile, bannerFile);
            redirect.addFlashAttribute("toast", "Đã tạo chiến dịch mới.");
            return "redirect:/admin/campaigns";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("campaignTypes", CampaignType.values());
            model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
            return "admin/campaigns/form";
        }
    }

    @GetMapping("/admin/campaigns/{id}/edit")
    public String editCampaignForm(@PathVariable Long id, Model model) {
        var campaign = campaignService.getById(id);
        model.addAttribute("campaign", campaign);
        model.addAttribute("form", CampaignForm.from(campaign));
        model.addAttribute("campaignTypes", CampaignType.values());
        model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
        return "admin/campaigns/form";
    }

    @PostMapping("/admin/campaigns/{id}")
    public String updateCampaign(@PathVariable Long id,
                                 @Valid @ModelAttribute("form") CampaignForm form,
                                 BindingResult binding,
                                 @RequestParam(required = false) MultipartFile videoFile,
                                 @RequestParam(required = false) MultipartFile posterFile,
                                 @RequestParam(required = false) MultipartFile bannerFile,
                                 Model model,
                                 RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("campaign", campaignService.getById(id));
            model.addAttribute("campaignTypes", CampaignType.values());
            model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
            return "admin/campaigns/form";
        }
        try {
            campaignService.update(id, form, videoFile, posterFile, bannerFile);
            redirect.addFlashAttribute("toast", "Đã cập nhật chiến dịch.");
            return "redirect:/admin/campaigns";
        } catch (BusinessException e) {
            model.addAttribute("campaign", campaignService.getById(id));
            model.addAttribute("error", e.getMessage());
            model.addAttribute("campaignTypes", CampaignType.values());
            model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
            return "admin/campaigns/form";
        }
    }

    @PostMapping("/admin/campaigns/{id}/toggle")
    public String toggleCampaign(@PathVariable Long id, RedirectAttributes redirect) {
        campaignService.toggleActive(id);
        redirect.addFlashAttribute("toast", "Đã thay đổi trạng thái chiến dịch.");
        return "redirect:/admin/campaigns";
    }

    @PostMapping("/admin/campaigns/{id}/delete")
    public String deleteCampaign(@PathVariable Long id, RedirectAttributes redirect) {
        campaignService.delete(id);
        redirect.addFlashAttribute("toast", "Đã xóa chiến dịch.");
        return "redirect:/admin/campaigns";
    }

    // ==================== LOOKBOOK ADMIN ====================

    @GetMapping("/admin/lookbooks/new")
    public String createLookbookForm(Model model) {
        model.addAttribute("form", new LookbookForm());
        model.addAttribute("allProducts", productRepository.findAll(Sort.by("name").ascending()));
        model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
        return "admin/campaigns/lookbook-form";
    }

    @PostMapping("/admin/lookbooks")
    public String createLookbook(@Valid @ModelAttribute("form") LookbookForm form,
                                 BindingResult binding,
                                 @RequestParam(required = false) MultipartFile coverFile,
                                 Model model,
                                 RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("allProducts", productRepository.findAll(Sort.by("name").ascending()));
            model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
            return "admin/campaigns/lookbook-form";
        }
        try {
            lookbookService.create(form, coverFile);
            redirect.addFlashAttribute("toast", "Đã tạo Lookbook mới.");
            return "redirect:/admin/campaigns";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("allProducts", productRepository.findAll(Sort.by("name").ascending()));
            model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
            return "admin/campaigns/lookbook-form";
        }
    }

    @GetMapping("/admin/lookbooks/{id}/edit")
    public String editLookbookForm(@PathVariable Long id, Model model) {
        var lookbook = lookbookService.getById(id);
        model.addAttribute("lookbook", lookbook);
        model.addAttribute("form", LookbookForm.from(lookbook));
        model.addAttribute("allProducts", productRepository.findAll(Sort.by("name").ascending()));
        model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
        return "admin/campaigns/lookbook-form";
    }

    @PostMapping("/admin/lookbooks/{id}")
    public String updateLookbook(@PathVariable Long id,
                                 @Valid @ModelAttribute("form") LookbookForm form,
                                 BindingResult binding,
                                 @RequestParam(required = false) MultipartFile coverFile,
                                 Model model,
                                 RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            model.addAttribute("lookbook", lookbookService.getById(id));
            model.addAttribute("allProducts", productRepository.findAll(Sort.by("name").ascending()));
            model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
            return "admin/campaigns/lookbook-form";
        }
        try {
            lookbookService.update(id, form, coverFile);
            redirect.addFlashAttribute("toast", "Đã cập nhật Lookbook.");
            return "redirect:/admin/campaigns";
        } catch (BusinessException e) {
            model.addAttribute("lookbook", lookbookService.getById(id));
            model.addAttribute("error", e.getMessage());
            model.addAttribute("allProducts", productRepository.findAll(Sort.by("name").ascending()));
            model.addAttribute("cloudinaryConfigured", imageService.isConfigured());
            return "admin/campaigns/lookbook-form";
        }
    }

    @PostMapping("/admin/lookbooks/{id}/toggle")
    public String toggleLookbook(@PathVariable Long id, RedirectAttributes redirect) {
        lookbookService.toggleActive(id);
        redirect.addFlashAttribute("toast", "Đã thay đổi trạng thái Lookbook.");
        return "redirect:/admin/campaigns";
    }

    @PostMapping("/admin/lookbooks/{id}/delete")
    public String deleteLookbook(@PathVariable Long id, RedirectAttributes redirect) {
        lookbookService.delete(id);
        redirect.addFlashAttribute("toast", "Đã xóa Lookbook.");
        return "redirect:/admin/campaigns";
    }
}
