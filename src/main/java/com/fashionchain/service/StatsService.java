package com.fashionchain.service;

import com.fashionchain.dto.BranchRevenueView;
import com.fashionchain.dto.DashboardData;
import com.fashionchain.entity.BranchInventory;
import com.fashionchain.entity.Order;
import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.entity.enums.TransferStatus;
import com.fashionchain.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Thống kê doanh thu thực tế từ DB:
 * - Doanh thu gộp = SUM(orders.total - orders.discount_amount) của các đơn COMPLETED.
 * - Hoàn tiền = SUM(return_requests.refund_amount) của các yêu cầu REFUNDED.
 * - Doanh thu thuần = Doanh thu gộp - Hoàn tiền.
 */
@Service
@Transactional(readOnly = true)
public class StatsService {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("dd/MM");

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final StoreBranchRepository branchRepository;
    private final ProductRepository productRepository;
    private final BranchInventoryRepository inventoryRepository;
    private final ReturnRequestRepository returnRepository;
    private final StockTransferRepository transferRepository;

    @Autowired
    public StatsService(OrderRepository orderRepository,
                        UserRepository userRepository,
                        StoreBranchRepository branchRepository,
                        ProductRepository productRepository,
                        BranchInventoryRepository inventoryRepository,
                        ReturnRequestRepository returnRepository,
                        StockTransferRepository transferRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.returnRepository = returnRepository;
        this.transferRepository = transferRepository;
    }

    public StatsService(OrderRepository orderRepository) {
        this(orderRepository, null, null, null, null, null, null);
    }

    /** [from, to) theo ngày. */
    public List<BranchRevenueView> revenueByBranch(LocalDate from, LocalDate to) {
        return orderRepository.revenueByBranch(from.atStartOfDay(), to.atStartOfDay());
    }

    /** 12 phần tử: index 0 = tháng 1. branchId null = toàn chuỗi. */
    public List<BigDecimal> revenueByMonth(Long branchId, int year) {
        BigDecimal[] months = new BigDecimal[12];
        Arrays.fill(months, BigDecimal.ZERO);
        for (Object[] row : orderRepository.revenueByMonth(branchId, year)) {
            int m = ((Number) row[0]).intValue();
            if (m >= 1 && m <= 12 && row[1] != null) {
                months[m - 1] = new BigDecimal(row[1].toString());
            }
        }
        return List.of(months);
    }

    /** Số đơn theo trạng thái (đủ tất cả trạng thái, thiếu thì 0). */
    public Map<OrderStatus, Long> statusCounts(Long branchId) {
        Map<OrderStatus, Long> counts = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) {
            counts.put(s, 0L);
        }
        for (Object[] row : orderRepository.statusCounts(branchId)) {
            counts.put((OrderStatus) row[0], ((Number) row[1]).longValue());
        }
        return counts;
    }

    /** Xây dựng đầy đủ dữ liệu Dashboard cho ADMIN / BRANCH_MANAGER / STAFF từ DB thật. */
    public DashboardData buildDashboard(Long branchId, int year, LocalDate fromDate, LocalDate toDate) {
        LocalDate effectiveFrom = fromDate != null ? fromDate : LocalDate.of(year, 1, 1);
        LocalDate effectiveTo = toDate != null ? toDate : LocalDate.of(year, 12, 31);
        if (effectiveTo.isBefore(effectiveFrom)) {
            effectiveTo = effectiveFrom;
        }
        LocalDateTime fromDt = effectiveFrom.atStartOfDay();
        LocalDateTime toDt = effectiveTo.plusDays(1).atStartOfDay();

        List<BigDecimal> monthly = revenueByMonth(branchId, year);
        List<BranchRevenueView> byBranch = orderRepository.revenueByBranch(fromDt, toDt).stream()
                .filter(r -> branchId == null || r.getBranchId().equals(branchId))
                .toList();

        List<Order> completedInRange = orderRepository.findCompletedInRange(branchId, fromDt, toDt);
        BigDecimal totalRevenue = completedInRange.stream()
                .map(o -> o.getTotal().subtract(o.getDiscountAmount() == null ? BigDecimal.ZERO : o.getDiscountAmount()).max(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal refunded = returnRepository == null ? BigDecimal.ZERO : returnRepository.refundedAmount(branchId, fromDt, toDt);
        if (refunded == null) refunded = BigDecimal.ZERO;
        BigDecimal netRevenue = totalRevenue.subtract(refunded).max(BigDecimal.ZERO);

        // Doanh thu theo ngày trong khoảng lọc (tối đa 31 ngày gần nhất có dữ liệu nếu khoảng quá dài)
        Map<LocalDate, BigDecimal> dailyMap = new TreeMap<>();
        for (Order o : completedInRange) {
            LocalDate d = o.getCreatedAt().toLocalDate();
            BigDecimal net = o.getTotal().subtract(o.getDiscountAmount() == null ? BigDecimal.ZERO : o.getDiscountAmount()).max(BigDecimal.ZERO);
            dailyMap.merge(d, net, BigDecimal::add);
        }
        List<String> dailyLabels = dailyMap.keySet().stream().map(d -> d.format(DAY_FMT)).toList();
        List<BigDecimal> dailyRevenue = new ArrayList<>(dailyMap.values());

        // Doanh thu theo năm
        List<String> yearlyLabels = new ArrayList<>();
        List<BigDecimal> yearlyRevenue = new ArrayList<>();
        for (Object[] r : orderRepository.revenueByYear(branchId)) {
            yearlyLabels.add(String.valueOf(((Number) r[0]).intValue()));
            yearlyRevenue.add(r[1] == null ? BigDecimal.ZERO : new BigDecimal(r[1].toString()));
        }

        Map<OrderStatus, Long> statusMap = statusCounts(branchId);
        long totalOrders = statusMap.values().stream().mapToLong(Long::longValue).sum();

        long totalCustomers = userRepository == null ? 0 : userRepository.countByRole(Role.CUSTOMER);
        long totalStaff = userRepository == null ? 0 : (branchId == null
                ? userRepository.countByRoleIn(List.of(Role.ADMIN, Role.BRANCH_MANAGER, Role.STAFF))
                : userRepository.countByBranchIdAndRoleIn(branchId, List.of(Role.BRANCH_MANAGER, Role.STAFF)));
        long totalBranches = branchRepository == null ? 0 : branchRepository.count();
        long totalProducts = productRepository == null ? 0 : productRepository.countByActiveTrue();
        long totalStock = inventoryRepository == null ? 0 : inventoryRepository.totalStock(branchId);
        long lowStockCount = inventoryRepository == null ? 0 : inventoryRepository.countLowStock(branchId);
        long outOfStockCount = inventoryRepository == null ? 0 : inventoryRepository.countOutOfStock(branchId);
        long pendingTransfers = transferRepository == null ? 0 : transferRepository.countByStatus(TransferStatus.PENDING);

        List<DashboardData.CategoryRevenue> categoryRevenues = orderRepository.revenueByCategory(branchId, fromDt, toDt)
                .stream()
                .map(r -> new DashboardData.CategoryRevenue(
                        (String) r[0],
                        r[1] == null ? BigDecimal.ZERO : new BigDecimal(r[1].toString()),
                        ((Number) r[2]).longValue()))
                .toList();

        List<DashboardData.ProductPerformance> topSelling = orderRepository.topSellingProducts(branchId, fromDt, toDt, PageRequest.of(0, 8))
                .stream()
                .map(r -> new DashboardData.ProductPerformance(
                        (Long) r[0], (String) r[1],
                        ((Number) r[2]).longValue(),
                        r[3] == null ? BigDecimal.ZERO : new BigDecimal(r[3].toString())))
                .toList();

        List<DashboardData.ProductPerformance> slowMoving = orderRepository.slowMovingProducts(branchId, PageRequest.of(0, 8))
                .stream()
                .map(r -> new DashboardData.ProductPerformance(
                        (Long) r[0], (String) r[1],
                        ((Number) r[2]).longValue(), BigDecimal.ZERO))
                .toList();

        List<BranchInventory> lowStockItems = inventoryRepository == null ? List.of()
                : inventoryRepository.findLowStockAlerts(branchId, PageRequest.of(0, 8));

        List<Order> recentOrders = orderRepository.adminSearch(branchId, null, PageRequest.of(0, 6)).getContent();

        return new DashboardData(
                totalRevenue, refunded, netRevenue,
                totalOrders, totalCustomers, totalStaff, totalBranches, totalProducts,
                totalStock, lowStockCount, outOfStockCount, pendingTransfers,
                dailyLabels, dailyRevenue, monthly, yearlyLabels, yearlyRevenue,
                byBranch, statusMap, categoryRevenues, topSelling, slowMoving,
                lowStockItems, recentOrders);
    }
}
