package com.fashionchain.service;

import com.fashionchain.dto.CampaignForm;
import com.fashionchain.dto.UploadedImage;
import com.fashionchain.entity.Campaign;
import com.fashionchain.entity.enums.CampaignType;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.CampaignRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@Service
public class CampaignService {

    private final CampaignRepository campaignRepository;
    private final ImageService imageService;

    public CampaignService(CampaignRepository campaignRepository, ImageService imageService) {
        this.campaignRepository = campaignRepository;
        this.imageService = imageService;
    }

    @Transactional(readOnly = true)
    public List<Campaign> findAll() {
        return campaignRepository.findAllByOrderByDisplayOrderAscIdDesc();
    }

    @Transactional(readOnly = true)
    public Campaign getById(Long id) {
        return campaignRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy chiến dịch"));
    }

    @Transactional(readOnly = true)
    public Optional<Campaign> activeHeroCampaign() {
        return campaignRepository.findByActiveTrueAndCampaignTypeOrderByDisplayOrderAscIdDesc(CampaignType.HERO_VIDEO)
                .stream()
                .filter(Campaign::isLiveNow)
                .findFirst();
    }

    @Transactional(readOnly = true)
    public List<Campaign> activeSeasonalCampaigns() {
        return campaignRepository.findByActiveTrueAndCampaignTypeOrderByDisplayOrderAscIdDesc(CampaignType.SEASONAL)
                .stream()
                .filter(Campaign::isLiveNow)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Campaign> activeHeroSlides() {
        return campaignRepository.findByActiveTrueOrderByDisplayOrderAscIdDesc()
                .stream()
                .filter(Campaign::isLiveNow)
                .toList();
    }

    @Transactional
    public Campaign create(CampaignForm form, MultipartFile videoFile, MultipartFile posterFile, MultipartFile bannerFile) {
        validateDates(form);
        Campaign c = new Campaign();
        applyForm(c, form);
        handleMediaUploads(c, videoFile, posterFile, bannerFile);
        return campaignRepository.save(c);
    }

    @Transactional
    public Campaign update(Long id, CampaignForm form, MultipartFile videoFile, MultipartFile posterFile, MultipartFile bannerFile) {
        validateDates(form);
        Campaign c = getById(id);
        applyForm(c, form);
        handleMediaUploads(c, videoFile, posterFile, bannerFile);
        return campaignRepository.save(c);
    }

    @Transactional
    public void toggleActive(Long id) {
        Campaign c = getById(id);
        c.setActive(!c.isActive());
        campaignRepository.save(c);
    }

    @Transactional
    public void delete(Long id) {
        Campaign c = getById(id);
        String oldVideo = c.getVideoPublicId();
        String oldPoster = c.getPosterPublicId();
        String oldBanner = c.getBannerPublicId();
        campaignRepository.delete(c);
        imageService.deleteVideo(oldVideo);
        imageService.delete(oldPoster);
        imageService.delete(oldBanner);
    }

    private void validateDates(CampaignForm form) {
        if (form.getStartDate() != null && form.getEndDate() != null && form.getEndDate().isBefore(form.getStartDate())) {
            throw new BusinessException("Ngày kết thúc phải sau ngày bắt đầu");
        }
    }

    private void applyForm(Campaign c, CampaignForm f) {
        c.setTitle(f.getTitle().trim());
        c.setSubtitle(trimToNull(f.getSubtitle()));
        c.setDescription(trimToNull(f.getDescription()));
        c.setCampaignType(f.getCampaignType() != null ? f.getCampaignType() : CampaignType.HERO_VIDEO);
        if (StringUtils.hasText(f.getVideoUrl())) c.setVideoUrl(f.getVideoUrl().trim());
        if (StringUtils.hasText(f.getPosterUrl())) c.setPosterUrl(f.getPosterUrl().trim());
        if (StringUtils.hasText(f.getBannerUrl())) c.setBannerUrl(f.getBannerUrl().trim());
        c.setCtaLabel(trimToNull(f.getCtaLabel()));
        c.setCtaUrl(trimToNull(f.getCtaUrl()));
        c.setSecondaryCtaLabel(trimToNull(f.getSecondaryCtaLabel()));
        c.setSecondaryCtaUrl(trimToNull(f.getSecondaryCtaUrl()));
        c.setStartDate(f.getStartDate());
        c.setEndDate(f.getEndDate());
        c.setActive(f.isActive());
        c.setDisplayOrder(f.getDisplayOrder());
    }

    private void handleMediaUploads(Campaign c, MultipartFile videoFile, MultipartFile posterFile, MultipartFile bannerFile) {
        if (videoFile != null && !videoFile.isEmpty()) {
            UploadedImage uploaded = imageService.uploadVideo(videoFile, "campaigns/videos");
            String oldId = c.getVideoPublicId();
            c.setVideoUrl(uploaded.url());
            c.setVideoPublicId(uploaded.publicId());
            imageService.deleteVideo(oldId);
        }
        if (posterFile != null && !posterFile.isEmpty()) {
            UploadedImage uploaded = imageService.upload(posterFile, "campaigns/posters");
            String oldId = c.getPosterPublicId();
            c.setPosterUrl(uploaded.url());
            c.setPosterPublicId(uploaded.publicId());
            imageService.delete(oldId);
        }
        if (bannerFile != null && !bannerFile.isEmpty()) {
            UploadedImage uploaded = imageService.upload(bannerFile, "campaigns/banners");
            String oldId = c.getBannerPublicId();
            c.setBannerUrl(uploaded.url());
            c.setBannerPublicId(uploaded.publicId());
            imageService.delete(oldId);
        }
    }

    private static String trimToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
