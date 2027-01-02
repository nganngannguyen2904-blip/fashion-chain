package com.fashionchain.dto;

import java.math.BigDecimal;

/** Projection cho thống kê doanh thu theo chi nhánh. */
public interface BranchRevenueView {
    Long getBranchId();
    String getBranchName();
    BigDecimal getRevenue();
    Long getOrderCount();
}
