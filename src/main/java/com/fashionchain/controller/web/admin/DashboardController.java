package com.fashionchain.controller.web.admin;

import com.fashionchain.dto.BranchRevenueView;
import com.fashionchain.dto.DashboardData;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.BranchService;
import com.fashionchain.service.StatsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/** Tổng quan theo vai trò: ADMIN toàn chuỗi, BRANCH_MANAGER chi nhánh phụ trách, STAFF tác vụ vận hành. */
@Controller
public class DashboardController {

    private final StatsService statsService;
    private final BranchService branchService;

    public DashboardController(StatsService statsService, BranchService branchService) {
        this.statsService = statsService;
        this.branchService = branchService;
    }

    @GetMapping("/admin")
    public String dashboard(@AuthenticationPrincipal AppUserDetails actor,
                            @RequestParam(required = false) Integer year,
                            @RequestParam(required = false) Long branchId,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                            Model model) {
        int y = year != null ? year : LocalDate.now().getYear();
        Long scopeBranchId = actor.hasRole(Role.ADMIN) ? branchId : actor.branchId();

        DashboardData data = statsService.buildDashboard(scopeBranchId, y, from, to);

        model.addAttribute("year", y);
        model.addAttribute("branchId", scopeBranchId);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("branches", branchService.findAll());
        model.addAttribute("data", data);
        // Giữ các biến cũ để tương thích ngược với mọi template/test hiện có
        model.addAttribute("monthly", data.monthlyRevenue());
        model.addAttribute("byBranch", data.branchRevenues());
        model.addAttribute("yearRevenue", data.monthlyRevenue().stream().reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("statusCounts", data.statusCounts());
        return "admin/dashboard";
    }

    /** Xuất báo cáo doanh thu dạng CSV UTF-8 (có BOM để mở thẳng bằng Microsoft Excel không lỗi tiếng Việt). */
    @GetMapping("/admin/export-revenue")
    public ResponseEntity<byte[]> exportRevenueCsv(@AuthenticationPrincipal AppUserDetails actor,
                                                   @RequestParam(required = false) Integer year,
                                                   @RequestParam(required = false) Long branchId,
                                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        int y = year != null ? year : LocalDate.now().getYear();
        Long scopeBranchId = actor.hasRole(Role.ADMIN) ? branchId : actor.branchId();
        DashboardData data = statsService.buildDashboard(scopeBranchId, y, from, to);

        StringBuilder csv = new StringBuilder();
        csv.append('\uFEFF'); // UTF-8 BOM cho Excel tiếng Việt
        csv.append("BÁO CÁO DOANH THU NẾP FASHION CHAIN\n");
        csv.append("Năm báo cáo,").append(y).append("\n");
        csv.append("Ngày xuất,").append(LocalDate.now()).append("\n\n");

        csv.append("TỔNG QUAN KPI\n");
        csv.append("Chỉ số,Giá trị\n");
        csv.append("Doanh thu gộp (VND),").append(data.totalRevenue()).append("\n");
        csv.append("Hoàn tiền (VND),").append(data.refundedAmount()).append("\n");
        csv.append("Doanh thu thuần (VND),").append(data.netRevenue()).append("\n");
        csv.append("Tổng đơn hàng,").append(data.totalOrders()).append("\n");
        csv.append("Tổng tồn kho,").append(data.totalStock()).append("\n\n");

        csv.append("DOANH THU THEO THÁNG (NĂM ").append(y).append(")\n");
        csv.append("Tháng,Doanh thu (VND)\n");
        for (int i = 0; i < data.monthlyRevenue().size(); i++) {
            csv.append("Tháng ").append(i + 1).append(",").append(data.monthlyRevenue().get(i)).append("\n");
        }
        csv.append("\n");

        csv.append("DOANH THU THEO CHI NHÁNH\n");
        csv.append("Chi nhánh,Số đơn,Doanh thu (VND)\n");
        for (BranchRevenueView b : data.branchRevenues()) {
            csv.append(escapeCsv(b.getBranchName())).append(",")
               .append(b.getOrderCount()).append(",")
               .append(b.getRevenue()).append("\n");
        }
        csv.append("\n");

        csv.append("SẢN PHẨM BÁN CHẠY\n");
        csv.append("Sản phẩm,Đã bán,Doanh thu (VND)\n");
        for (DashboardData.ProductPerformance p : data.topSelling()) {
            csv.append(escapeCsv(p.productName())).append(",")
               .append(p.unitsSold()).append(",")
               .append(p.revenue()).append("\n");
        }

        String filename = "bao-cao-doanh-thu-nep-" + y + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String escapeCsv(String v) {
        if (v == null) return "";
        String s = v.replace("\"", "\"\"");
        return (s.contains(",") || s.contains("\"") || s.contains("\n")) ? "\"" + s + "\"" : s;
    }
}
