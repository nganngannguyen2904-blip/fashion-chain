package com.fashionchain.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Giỏ hàng nhóm theo chi nhánh lấy hàng: mỗi nhóm sẽ thành một đơn riêng khi đặt hàng. */
public record CartView(List<BranchGroup> groups, BigDecimal total, BigDecimal shippingFee, int count) {

    /**
     * available = tổng tồn các chi nhánh đang hoạt động; stockByBranch = tồn từng chi nhánh đang hoạt động;
     * branchId/branchName = chi nhánh khách chọn lấy hàng cho dòng này.
     */
    public record CartLine(Long variantId, String productName, String slug, String imageUrl, String color, String size,
                           BigDecimal unitPrice, int quantity, BigDecimal lineTotal, int available,
                           Map<Long, Integer> stockByBranch, Long branchId, String branchName) {

        public int stockAt(Long branch) {
            return branch == null ? available : stockByBranch.getOrDefault(branch, 0);
        }

        /** Tồn tại chi nhánh đã chọn (0 nếu chi nhánh tạm ngưng). */
        public int stockHere() {
            return stockAt(branchId);
        }
    }

    public record BranchGroup(Long branchId, String branchName, List<CartLine> lines, BigDecimal subtotal,
                              BigDecimal shippingFee) {

        public boolean hasShortage() {
            return lines.stream().anyMatch(l -> l.stockHere() < l.quantity());
        }
    }

    public List<CartLine> lines() {
        return groups.stream().flatMap(g -> g.lines().stream()).toList();
    }

    public BigDecimal grandTotal() {
        return total.add(shippingFee);
    }

    /** Có dòng nào chi nhánh đã chọn không đủ hàng -> chưa cho đặt. */
    public boolean hasShortage() {
        return groups.stream().anyMatch(BranchGroup::hasShortage);
    }

    public boolean isEmpty() {
        return groups.isEmpty();
    }
}
