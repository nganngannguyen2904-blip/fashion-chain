package com.fashionchain.dto;

import java.util.List;
import java.util.Map;

/** Số liệu thật trên thẻ sản phẩm: đã bán, số chi nhánh còn hàng, đánh giá, ảnh hover và bộ swatch màu động. */
public record ProductCardStats(Map<Long, Long> soldByProduct,
                               Map<Long, Long> branchesByProduct,
                               Map<Long, Double> ratingAvgByProduct,
                               Map<Long, Long> ratingCountByProduct,
                               Map<Long, String> hoverImageByProduct,
                               Map<Long, List<String>> colorsByProduct,
                               Map<Long, List<ColorSwatchView>> swatchesByProduct) {

    public ProductCardStats(Map<Long, Long> soldByProduct, Map<Long, Long> branchesByProduct) {
        this(soldByProduct, branchesByProduct, Map.of(), Map.of(), Map.of(), Map.of(), Map.of());
    }

    public ProductCardStats(Map<Long, Long> soldByProduct, Map<Long, Long> branchesByProduct,
                            Map<Long, Double> ratingAvgByProduct, Map<Long, Long> ratingCountByProduct,
                            Map<Long, String> hoverImageByProduct, Map<Long, List<String>> colorsByProduct) {
        this(soldByProduct, branchesByProduct, ratingAvgByProduct, ratingCountByProduct,
                hoverImageByProduct, colorsByProduct, Map.of());
    }

    public long sold(Long productId) {
        return soldByProduct.getOrDefault(productId, 0L);
    }

    public long branchesInStock(Long productId) {
        return branchesByProduct.getOrDefault(productId, 0L);
    }

    public double ratingAvg(Long productId) {
        return ratingAvgByProduct.getOrDefault(productId, 0.0);
    }

    public long ratingCount(Long productId) {
        return ratingCountByProduct.getOrDefault(productId, 0L);
    }

    public String hoverImage(Long productId) {
        return hoverImageByProduct.get(productId);
    }

    public List<String> colors(Long productId) {
        return colorsByProduct.getOrDefault(productId, List.of());
    }

    public List<ColorSwatchView> swatches(Long productId) {
        return swatchesByProduct.getOrDefault(productId, List.of());
    }
}
