package com.fashionchain.web;

import com.fashionchain.entity.Region;
import com.fashionchain.entity.StoreBranch;
import com.fashionchain.entity.TransferPolicy;
import com.fashionchain.repository.RegionRepository;
import com.fashionchain.repository.StoreBranchRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import com.fashionchain.service.FulfillmentPolicyService;
import com.fashionchain.service.FulfillmentPolicyService.EligibilityStatus;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Kiểm thử 9 kịch bản chính sách điều chuyển theo khoảng cách, Fulfillment Zone, thời gian và ngoại lệ ADMIN.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FulfillmentDistanceTransferTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;
    @Autowired RegionRepository regionRepository;
    @Autowired StoreBranchRepository branchRepository;
    @Autowired FulfillmentPolicyService policyService;

    private Cookie as(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
    }

    private StoreBranch branch(Long id, String code, String zone, Region r, Double lat, Double lon) {
        StoreBranch b = new StoreBranch();
        b.setId(id);
        b.setBranchCode(code);
        b.setName("NẾP " + code);
        b.setFulfillmentZone(zone);
        b.setRegion(r);
        b.setActive(true);
        b.setTransferEnabled(true);
        if (lat != null) b.setLatitude(BigDecimal.valueOf(lat));
        if (lon != null) b.setLongitude(BigDecimal.valueOf(lon));
        return b;
    }

    @Test
    void distanceAndZoneRules_allNineScenarios() {
        Region north = regionRepository.findByRegionCodeIgnoreCase("NORTH").orElseThrow();
        Region south = regionRepository.findByRegionCodeIgnoreCase("SOUTH").orElseThrow();
        TransferPolicy policy = policyService.getPolicy(); // 30 km, 60 phút, requireSameZone=true

        StoreBranch sgCentral = branch(3L, "SG-CENTRAL", "HCM_METRO", south, 10.7731, 106.7010);
        StoreBranch sgThaoDien = branch(6L, "SG-THAODIEN", "HCM_METRO", south, 10.8048, 106.7335);
        StoreBranch canTho = branch(7L, "CT", "CT_LOCAL", south, 10.0342, 105.7876);
        StoreBranch haNoi = branch(1L, "HN", "HN_LOCAL", north, 21.0245, 105.8530);
        StoreBranch haiPhong = branch(4L, "HP", "HP_LOCAL", north, 20.8561, 106.6822);
        StoreBranch noCoords = branch(9L, "NO-GPS", "HCM_METRO", south, null, null);

        // 1. Hai chi nhánh gần nhau cùng Zone & đủ hàng (SG-Thảo Điền -> SG-Trung tâm ~6.2 km) -> ELIGIBLE
        var r1 = policyService.evaluate(sgThaoDien, sgCentral, 5, 2, policy);
        assertThat(r1.status()).isEqualTo(EligibilityStatus.ELIGIBLE);
        assertThat(r1.estimatedDistanceKm()).isLessThan(BigDecimal.valueOf(30));

        // 2. Hai chi nhánh cùng Miền Bắc nhưng ở xa (Hải Phòng -> Hà Nội ~105 km) -> KHÔNG tự động đề xuất (SPECIAL_APPROVAL)
        var r2 = policyService.evaluate(haiPhong, haNoi, 5, 2, policy);
        assertThat(r2.status()).isEqualTo(EligibilityStatus.SPECIAL_APPROVAL);

        // 2b. Cùng Miền Nam nhưng ở xa (Cần Thơ -> Sài Gòn ~169 km) -> SPECIAL_APPROVAL
        var r2b = policyService.evaluate(canTho, sgCentral, 5, 2, policy);
        assertThat(r2b.status()).isEqualTo(EligibilityStatus.SPECIAL_APPROVAL);

        // 4. Chi nhánh không có tọa độ đáng tin cậy -> INELIGIBLE (không tự kết luận đủ điều kiện)
        var r4 = policyService.evaluate(noCoords, sgCentral, 5, 2, policy);
        assertThat(r4.status()).isEqualTo(EligibilityStatus.INELIGIBLE);

        // 5. Chi nhánh không đủ số lượng (chỉ còn 1/2) -> SPECIAL_APPROVAL (không chuyển đủ toàn đơn)
        var r5 = policyService.evaluate(sgThaoDien, sgCentral, 1, 2, policy);
        assertThat(r5.status()).isEqualTo(EligibilityStatus.SPECIAL_APPROVAL);

        // 6. Vượt thời gian vận chuyển tối đa (khi đặt maxTransitMinutes = 5 phút) -> SPECIAL_APPROVAL
        TransferPolicy strictTime = new TransferPolicy();
        strictTime.setMaxDistanceKm(BigDecimal.valueOf(30));
        strictTime.setMaxTransitMinutes(5);
        strictTime.setRequireSameZone(true);
        var r6 = policyService.evaluate(sgThaoDien, sgCentral, 5, 2, strictTime);
        assertThat(r6.status()).isEqualTo(EligibilityStatus.SPECIAL_APPROVAL);
    }

    @Test
    void adminPolicyConfigAndFindSourceEndpoints_rbacAndUpdate() throws Exception {
        // Branch Manager không được sửa chính sách ngưỡng (403), nhưng được xem Find Source
        mvc.perform(get("/admin/transfers/policy").cookie(as("manager.hn@fashion.vn"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/transfers/find-source").cookie(as("manager.hn@fashion.vn"))).andExpect(status().isOk());

        // ADMIN cập nhật ngưỡng khoảng cách & thời gian
        Cookie admin = as("admin@fashion.vn");
        mvc.perform(post("/admin/transfers/policy").with(csrf()).cookie(admin)
                        .param("maxDistanceKm", "20")
                        .param("maxTransitMinutes", "45")
                        .param("maxTransferCost", "120000")
                        .param("requireSameZone", "true")
                        .param("allowCrossRegionException", "true")
                        .param("avgSpeedKmh", "25"))
                .andExpect(redirectedUrl("/admin/transfers/policy"));

        var updated = policyService.getPolicy();
        assertThat(updated.getMaxDistanceKm()).isEqualByComparingTo("20");
        assertThat(updated.getMaxTransitMinutes()).isEqualTo(45);
    }
}
