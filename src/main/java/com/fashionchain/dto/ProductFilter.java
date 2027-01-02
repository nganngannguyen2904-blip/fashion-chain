package com.fashionchain.dto;

import com.fashionchain.entity.enums.ProductGender;
import com.fashionchain.entity.enums.ProductStyle;

import java.math.BigDecimal;
import java.util.List;

/**
 * Bộ lọc trang /products (bind từ query string). null = bỏ qua điều kiện.
 * branch/size/color: chỉ lấy sản phẩm còn biến thể khớp với tồn > 0 (ở chi nhánh đó nếu có chọn).
 */
public record ProductFilter(String q, Long category, Long branch, BigDecimal minPrice, BigDecimal maxPrice,
                            String size, String color, String sort, Boolean onSale, Boolean inStockOnly,
                            ProductStyle style, ProductGender gender) {

    public static final List<String> SORTS = List.of("new", "sold", "priceAsc", "priceDesc", "nameAsc");

    public static ProductFilter of(String q, Long category, Long branch, BigDecimal minPrice, BigDecimal maxPrice,
                                   String size, String color, String sort) {
        return new ProductFilter(q, category, branch, minPrice, maxPrice, size, color, sort, null, null, null, null);
    }

    public String sortKey() {
        return sort != null && SORTS.contains(sort) ? sort : "new";
    }

    public String sortLabel(String key) {
        return switch (key) {
            case "sold" -> "Bán chạy";
            case "priceAsc" -> "Giá thấp → cao";
            case "priceDesc" -> "Giá cao → thấp";
            case "nameAsc" -> "Tên A → Z";
            default -> "Mới nhất";
        };
    }

    public boolean hasActiveFilters() {
        return (q != null && !q.isBlank()) || category != null || style != null || gender != null || branch != null
                || minPrice != null || maxPrice != null
                || (size != null && !size.isBlank()) || (color != null && !color.isBlank())
                || Boolean.TRUE.equals(onSale) || Boolean.TRUE.equals(inStockOnly);
    }
}
