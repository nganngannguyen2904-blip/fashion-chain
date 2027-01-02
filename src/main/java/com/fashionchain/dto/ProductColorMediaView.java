package com.fashionchain.dto;

import java.util.List;

/**
 * Dữ liệu ảnh theo từng màu sắc của một sản phẩm — tuần tự hóa thành JSON an toàn cho
 * trang chi tiết sản phẩm, Quick View và trang quản trị sản phẩm.
 */
public final class ProductColorMediaView {

    private ProductColorMediaView() {}

    public record ImageItem(Long id, String url, int sortOrder, boolean primary) {}

    public record ColorGroup(
            Long id,
            String code,
            String name,
            String hexCode,
            int sortOrder,
            int variantCount,
            boolean hasColorImages,
            boolean hasPrimaryImage,
            String primaryImageUrl,
            List<ImageItem> images,
            List<ImageItem> resolvedImages,
            boolean usingFallback
    ) {}

    public record ProductMedia(
            Long productId,
            String fallbackImageUrl,
            List<ImageItem> generalImages,
            List<ColorGroup> colors
    ) {
        public long colorsWithImagesCount() {
            return colors.stream().filter(ColorGroup::hasColorImages).count();
        }

        public long colorsMissingImagesCount() {
            return colors.stream().filter(c -> !c.hasColorImages()).count();
        }
    }
}
