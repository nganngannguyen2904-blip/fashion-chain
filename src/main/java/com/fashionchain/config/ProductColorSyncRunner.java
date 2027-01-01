package com.fashionchain.config;

import com.fashionchain.service.ProductColorService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Tự động đồng bộ bảng product_colors và liên kết product_variants.product_color_id
 * cho toàn bộ sản phẩm hiện có khi ứng dụng khởi động (idempotent, không làm mất ảnh cũ).
 */
@Component
public class ProductColorSyncRunner {

    private final ProductColorService productColorService;

    public ProductColorSyncRunner(ProductColorService productColorService) {
        this.productColorService = productColorService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        productColorService.syncAllProducts();
    }
}
