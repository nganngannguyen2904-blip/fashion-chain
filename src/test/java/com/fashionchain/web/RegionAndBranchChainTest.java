package com.fashionchain.web;

import com.fashionchain.entity.Region;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.repository.RegionRepository;
import com.fashionchain.repository.StoreBranchRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Kiểm thử cơ cấu 3 Miền, phân quyền REGION_MANAGER, chống trùng branchCode và trang Find A Store. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RegionAndBranchChainTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired RegionRepository regionRepository;
    @Autowired StoreBranchRepository branchRepository;
    @Autowired UserRepository userRepository;

    private Cookie as(User user) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(user));
    }

    private Cookie asEmail(String email) {
        return as(userRepository.findByEmail(email).orElseThrow());
    }

    @Test
    void threeRegionsExist_andFindAStoreRendersGroupedByRegion() throws Exception {
        var regions = regionRepository.findAllByOrderByDisplayOrderAscIdAsc();
        assertThat(regions).hasSize(3);
        assertThat(regions).extracting(Region::getRegionCode).containsExactly("NORTH", "CENTRAL", "SOUTH");
        assertThat(regions).extracting(Region::getRegionName).containsExactly("Miền Bắc", "Miền Trung", "Miền Nam");

        mvc.perform(get("/stores"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Miền Bắc")))
                .andExpect(content().string(containsString("Miền Trung")))
                .andExpect(content().string(containsString("Miền Nam")))
                .andExpect(content().string(not(containsString("Store 01"))));
    }

    @Test
    void regionManager_scopedToOwnRegionOnly_cannotAccessOtherRegionOrCreateBranch() throws Exception {
        Region north = regionRepository.findByRegionCodeIgnoreCase("NORTH").orElseThrow();
        Region central = regionRepository.findByRegionCodeIgnoreCase("CENTRAL").orElseThrow();
        Region south = regionRepository.findByRegionCodeIgnoreCase("SOUTH").orElseThrow();
        branchRepository.findById(1L).orElseThrow().setRegion(north);
        branchRepository.findById(2L).orElseThrow().setRegion(central);
        branchRepository.findById(3L).orElseThrow().setRegion(south);
        branchRepository.flush();

        User northManager = new User();
        northManager.setEmail("test.region.north@fashion.vn");
        northManager.setPasswordHash("$2a$10$xb6GlzK4D8h.76XWppES4uwZG2MqljA2nTlP2tNJdhsl2XFXFW/1e");
        northManager.setFullName("Quản lý Miền Bắc Test");
        northManager.setRole(Role.REGION_MANAGER);
        northManager.setRegion(north);
        northManager.setEnabled(true);
        userRepository.save(northManager);

        Cookie rm = as(northManager);

        // Được xem trang Quản lý Miền & danh sách chi nhánh (chỉ thấy Miền Bắc)
        mvc.perform(get("/admin/regions").cookie(rm))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Miền Bắc")))
                .andExpect(content().string(not(containsString("Miền Nam"))));

        // Được xem chi tiết chi nhánh 1 (Hà Nội - thuộc Miền Bắc)
        mvc.perform(get("/admin/branches/1").cookie(rm)).andExpect(status().isOk());

        // Bị chặn 403 khi cố truy cập chi nhánh 2 (Đà Nẵng - Miền Trung) hoặc chi nhánh 3 (TP.HCM - Miền Nam)
        mvc.perform(get("/admin/branches/2").cookie(rm)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/branches/3").cookie(rm)).andExpect(status().isForbidden());

        // Không có quyền tạo mới chi nhánh (chỉ ADMIN)
        mvc.perform(get("/admin/branches/new").cookie(rm)).andExpect(status().isForbidden());
    }

    @Test
    void admin_createBranchWithUniqueAndDuplicateCode() throws Exception {
        Cookie admin = asEmail("admin@fashion.vn");
        Region north = regionRepository.findByRegionCodeIgnoreCase("NORTH").orElseThrow();

        mvc.perform(post("/admin/branches").with(csrf()).cookie(admin)
                        .param("branchCode", "HP")
                        .param("name", "NẾP Hải Phòng")
                        .param("regionId", String.valueOf(north.getId()))
                        .param("city", "Hải Phòng")
                        .param("address", "Khu vực Hồng Bàng, Hải Phòng [DEMO]")
                        .param("phone", "02253821000"))
                .andExpect(redirectedUrl("/admin/branches?saved"));
        assertThat(branchRepository.existsByBranchCodeIgnoreCase("HP")).isTrue();

        // Trùng mã HP -> từ chối và hiện lỗi
        mvc.perform(post("/admin/branches").with(csrf()).cookie(admin)
                        .param("branchCode", "HP")
                        .param("name", "NẾP Hải Phòng 2")
                        .param("regionId", String.valueOf(north.getId()))
                        .param("address", "Địa chỉ khác"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("đã tồn tại")));
    }
}
