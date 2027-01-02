package com.fashionchain.dto;

/** Swatch màu động trên thẻ sản phẩm (Trang chủ, Danh sách, Danh mục, Yêu thích). */
public record ColorSwatchView(
        Long colorId,
        String code,
        String name,
        String hexCode,
        String imageUrl,
        String backImageUrl,
        boolean hasColorImages
) {}
