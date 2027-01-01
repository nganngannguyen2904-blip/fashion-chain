package com.fashionchain.dto;

import com.fashionchain.entity.Campaign;
import com.fashionchain.entity.enums.CampaignType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Getter @Setter
public class CampaignForm {

    @NotBlank(message = "Vui lòng nhập tiêu đề chiến dịch")
    @Size(max = 200, message = "Tiêu đề tối đa 200 ký tự")
    private String title;

    @Size(max = 255, message = "Tiêu đề phụ tối đa 255 ký tự")
    private String subtitle;

    @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
    private String description;

    private CampaignType campaignType = CampaignType.HERO_VIDEO;

    @Size(max = 500)
    private String videoUrl;

    @Size(max = 500)
    private String posterUrl;

    @Size(max = 500)
    private String bannerUrl;

    @Size(max = 80)
    private String ctaLabel = "EXPLORE COLLECTION";

    @Size(max = 300)
    private String ctaUrl = "/products";

    @Size(max = 80)
    private String secondaryCtaLabel = "WATCH CAMPAIGN";

    @Size(max = 300)
    private String secondaryCtaUrl = "/lookbook";

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime startDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime endDate;

    private boolean active = true;

    private int displayOrder = 0;

    public static CampaignForm from(Campaign c) {
        CampaignForm f = new CampaignForm();
        f.setTitle(c.getTitle());
        f.setSubtitle(c.getSubtitle());
        f.setDescription(c.getDescription());
        f.setCampaignType(c.getCampaignType());
        f.setVideoUrl(c.getVideoUrl());
        f.setPosterUrl(c.getPosterUrl());
        f.setBannerUrl(c.getBannerUrl());
        f.setCtaLabel(c.getCtaLabel());
        f.setCtaUrl(c.getCtaUrl());
        f.setSecondaryCtaLabel(c.getSecondaryCtaLabel());
        f.setSecondaryCtaUrl(c.getSecondaryCtaUrl());
        f.setStartDate(c.getStartDate());
        f.setEndDate(c.getEndDate());
        f.setActive(c.isActive());
        f.setDisplayOrder(c.getDisplayOrder());
        return f;
    }
}
