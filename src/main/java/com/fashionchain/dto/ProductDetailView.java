package com.fashionchain.dto;

import com.fashionchain.entity.Product;
import com.fashionchain.entity.StoreBranch;

import java.util.List;
import java.util.Map;

/** Dữ liệu trang chi tiết sản phẩm: tồn kho từng biến thể tại từng chi nhánh đang hoạt động + bộ ảnh theo màu động. */
public record ProductDetailView(Product product, List<VariantStock> variants,
                                List<String> colors, List<String> sizes, List<StoreBranch> branches,
                                ProductColorMediaView.ProductMedia colorMedia) {

    public ProductDetailView(Product product, List<VariantStock> variants,
                             List<String> colors, List<String> sizes, List<StoreBranch> branches) {
        this(product, variants, colors, sizes, branches, null);
    }

    public record VariantStock(Long id, Long colorId, String colorCode, String color, String size,
                               Map<Long, Integer> stockByBranch, int total) {
        public VariantStock(Long id, String color, String size, Map<Long, Integer> stockByBranch, int total) {
            this(id, null, null, color, size, stockByBranch, total);
        }
    }
}
