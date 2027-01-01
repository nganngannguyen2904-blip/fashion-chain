package com.fashionchain.dto;

import com.fashionchain.entity.Lookbook;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter @Setter
public class LookbookForm {

    @NotBlank(message = "Vui lòng nhập tên bộ sưu tập Lookbook")
    @Size(max = 200, message = "Tên tối đa 200 ký tự")
    private String title;

    @Size(max = 80)
    private String season;

    @Size(max = 255)
    private String subtitle;

    @Size(max = 1500)
    private String description;

    @Size(max = 500)
    private String coverImageUrl;

    private String galleryImages;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime startDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime endDate;

    private boolean active = true;

    private int displayOrder = 0;

    private List<Long> productIds = new ArrayList<>();

    public static LookbookForm from(Lookbook l) {
        LookbookForm f = new LookbookForm();
        f.setTitle(l.getTitle());
        f.setSeason(l.getSeason());
        f.setSubtitle(l.getSubtitle());
        f.setDescription(l.getDescription());
        f.setCoverImageUrl(l.getCoverImageUrl());
        f.setGalleryImages(l.getGalleryImages());
        f.setStartDate(l.getStartDate());
        f.setEndDate(l.getEndDate());
        f.setActive(l.isActive());
        f.setDisplayOrder(l.getDisplayOrder());
        f.setProductIds(l.getItems().stream().map(i -> i.getProduct().getId()).toList());
        return f;
    }
}
