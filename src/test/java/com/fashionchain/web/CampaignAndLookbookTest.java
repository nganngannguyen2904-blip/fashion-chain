package com.fashionchain.web;

import com.fashionchain.repository.CampaignRepository;
import com.fashionchain.repository.LookbookRepository;
import com.fashionchain.repository.NewsletterSubscriberRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import com.fashionchain.service.ImageService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Kiểm thử tích hợp cho Hero Video Campaign, Lookbook / Shop The Look, Newsletter và Campaign Admin RBAC. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CampaignAndLookbookTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;
    @Autowired CampaignRepository campaignRepository;
    @Autowired LookbookRepository lookbookRepository;
    @Autowired NewsletterSubscriberRepository newsletterRepository;

    private Cookie as(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
    }

    @Test
    void homepage_rendersHeroVideoAndEditorialSections() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("heroCampaignVideo")))
                .andExpect(content().string(containsString("CHIẾN DỊCH NẾP 2027")))
                .andExpect(content().string(containsString("KHÁM PHÁ BỘ SƯU TẬP")))
                .andExpect(content().string(containsString("XEM VIDEO GIỚI THIỆU")))
                .andExpect(content().string(containsString("newsletterForm")));
    }

    @Test
    void publicPages_lookbookAndAbout_renderCleanly() throws Exception {
        mvc.perform(get("/lookbook")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Bộ ảnh phối đồ")));
        mvc.perform(get("/about")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Thiết kế tối giản. Phong cách bền lâu.")));
    }

    @Test
    void newsletter_subscribeValidAndInvalid() throws Exception {
        mvc.perform(post("/api/newsletter/subscribe")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"editorial.fan@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));
        assertThat(newsletterRepository.existsByEmailIgnoreCase("editorial.fan@example.com")).isTrue();

        mvc.perform(post("/api/newsletter/subscribe")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminCampaignsAndLookbooks_rbacAndCrud() throws Exception {
        // STAFF & BRANCH_MANAGER bị chặn 403
        mvc.perform(get("/admin/campaigns").cookie(as("staff.hn@fashion.vn"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/campaigns").cookie(as("manager.hn@fashion.vn"))).andExpect(status().isForbidden());

        Cookie admin = as("admin@fashion.vn");
        mvc.perform(get("/admin/campaigns").cookie(admin)).andExpect(status().isOk());
        mvc.perform(get("/admin/campaigns/new").cookie(admin)).andExpect(status().isOk());
        mvc.perform(get("/admin/lookbooks/new").cookie(admin)).andExpect(status().isOk());

        // Tạo Campaign mới
        long beforeCampaigns = campaignRepository.count();
        mvc.perform(multipart("/admin/campaigns")
                        .file(new MockMultipartFile("videoFile", "", "application/octet-stream", new byte[0]))
                        .with(csrf()).cookie(admin)
                        .param("title", "AUTUMN TEST 2026")
                        .param("subtitle", "Timeless layers")
                        .param("campaignType", "HERO_VIDEO")
                        .param("videoUrl", "/videos/nep-campaign-2026.mp4")
                        .param("active", "true")
                        .param("displayOrder", "0"))
                .andExpect(redirectedUrl("/admin/campaigns"));
        assertThat(campaignRepository.count()).isEqualTo(beforeCampaigns + 1);

        // Tạo Lookbook liên kết sản phẩm thật (id=1) và mở trang Shop The Look
        mvc.perform(multipart("/admin/lookbooks")
                        .file(new MockMultipartFile("coverFile", "", "application/octet-stream", new byte[0]))
                        .with(csrf()).cookie(admin)
                        .param("title", "Test Office Edit")
                        .param("season", "SS26")
                        .param("active", "true")
                        .param("productIds", "1", "5"))
                .andExpect(redirectedUrl("/admin/campaigns"));
        assertThat(lookbookRepository.existsBySlug("test-office-edit")).isTrue();

        mvc.perform(get("/lookbook/test-office-edit"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Test Office Edit")))
                .andExpect(content().string(containsString("Áo thun Basic Cotton")));
    }

    @Test
    void shopTheLook_batchCartApi_customerAllowedStaffForbidden() throws Exception {
        mvc.perform(post("/api/cart/batch")
                        .with(csrf())
                        .cookie(as("staff.hn@fashion.vn"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"variantId\":1,\"quantity\":1,\"branchId\":1}]}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/cart/batch")
                        .with(csrf())
                        .cookie(as("customer1@fashion.vn"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"variantId\":2,\"quantity\":1,\"branchId\":3}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.added").value(1));
    }

    @Test
    void videoSignatureValidation_acceptsMp4AndRejectsFake() {
        byte[] mp4 = new byte[]{0, 0, 0, 24, 'f', 't', 'y', 'p', 'm', 'p', '4', '2'};
        byte[] fake = "not a video file".getBytes();
        assertThat(ImageService.hasValidVideoSignature(mp4)).isTrue();
        assertThat(ImageService.hasValidVideoSignature(fake)).isFalse();
    }
}
