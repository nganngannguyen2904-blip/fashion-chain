package com.fashionchain.dto;

import com.fashionchain.entity.BranchInventory;
import com.fashionchain.entity.Order;
import com.fashionchain.entity.enums.OrderStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record DashboardData(
        BigDecimal totalRevenue,
        BigDecimal refundedAmount,
        BigDecimal netRevenue,
        long totalOrders,
        long totalCustomers,
        long totalStaff,
        long totalBranches,
        long totalProducts,
        long totalStock,
        long lowStockCount,
        long outOfStockCount,
        long pendingTransfers,
        List<String> dailyLabels,
        List<BigDecimal> dailyRevenue,
        List<BigDecimal> monthlyRevenue,
        List<String> yearlyLabels,
        List<BigDecimal> yearlyRevenue,
        List<BranchRevenueView> branchRevenues,
        Map<OrderStatus, Long> statusCounts,
        List<CategoryRevenue> categoryRevenues,
        List<ProductPerformance> topSelling,
        List<ProductPerformance> slowMoving,
        List<BranchInventory> lowStockItems,
        List<Order> recentOrders
) {
    public record CategoryRevenue(String categoryName, BigDecimal revenue, long unitsSold) {}
    public record ProductPerformance(Long productId, String productName, long unitsSold, BigDecimal revenue) {}
}
