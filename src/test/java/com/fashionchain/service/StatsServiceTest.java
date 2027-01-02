package com.fashionchain.service;

import com.fashionchain.dto.BranchRevenueView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** So kết quả JPQL với SQL thuần trên dữ liệu mẫu (đơn 2026). */
@SpringBootTest
@Transactional
class StatsServiceTest {

    @Autowired StatsService statsService;
    @Autowired JdbcTemplate jdbc;

    @Test
    void revenueByBranch_onlyCompletedOrders() {
        Map<Long, BigDecimal> expected = jdbc.query(
                "select branch_id, sum(total) s from orders where status='COMPLETED' group by branch_id",
                (rs, i) -> Map.entry(rs.getLong(1), rs.getBigDecimal(2)))
                .stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        List<BranchRevenueView> rows = statsService.revenueByBranch(LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1));
        assertThat(rows).hasSize(expected.size());
        rows.forEach(r -> assertThat(r.getRevenue()).isEqualByComparingTo(expected.get(r.getBranchId())));
    }

    @Test
    void revenueByMonth_twelveSlots_filteredByBranch() {
        List<BigDecimal> all = statsService.revenueByMonth(null, 2026);
        assertThat(all).hasSize(12);
        BigDecimal sep = jdbc.queryForObject(
                "select coalesce(sum(total),0) from orders where status='COMPLETED' and month(created_at)=9 and year(created_at)=2026",
                BigDecimal.class);
        assertThat(all.get(8)).isEqualByComparingTo(sep);
        assertThat(all.get(0)).isEqualByComparingTo(BigDecimal.ZERO);

        BigDecimal hcmTotal = jdbc.queryForObject(
                "select coalesce(sum(total),0) from orders where status='COMPLETED' and branch_id=3", BigDecimal.class);
        assertThat(statsService.revenueByMonth(3L, 2026).stream().reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo(hcmTotal);
    }

    @Test
    void statusCounts_byBranch() {
        Map<?, Long> counts = statsService.statusCounts(1L);
        Long expected = jdbc.queryForObject("select count(*) from orders where branch_id=1", Long.class);
        assertThat(counts.values().stream().mapToLong(Long::longValue).sum()).isEqualTo(expected);
    }
}
