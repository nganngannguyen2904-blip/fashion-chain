package com.fashionchain.web;

import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.repository.StoreBranchRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Render thật các trang Thymeleaf trên dữ liệu mẫu, kiểm tra phân quyền. Rollback sau mỗi test. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CatalogPagesTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;
    @Autowired StoreBranchRepository branchRepository;
    @Autowired ProductRepository productRepository;
    @Autowired BranchInventoryRepository inventoryRepository;

    private Cookie as(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
    }

    @Test
    void shopPages_public() throws Exception {
        mvc.perform(get("/products")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Áo Blazer Basic"))); // mới nhất lên đầu
        mvc.perform(get("/products").param("category", "3").param("q", "slim"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Quần jeans Slim Fit")))
                .andExpect(content().string(not(containsString("Áo thun Basic Cotton"))));
        mvc.perform(get("/products/ao-thun-basic-cotton")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Fashion Chain TP.HCM")));
        mvc.perform(get("/products").param("page", "1")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Áo thun Basic Cotton")));
    }

    @Test
    void unknownProduct_404Page() throws Exception {
        mvc.perform(get("/products/khong-co")).andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Không tìm thấy sản phẩm")));
    }

    @Test
    void adminPages_renderForAdmin() throws Exception {
        Cookie admin = as("admin@fashion.vn");
        for (String url : new String[]{"/admin", "/admin/branches", "/admin/branches/new", "/admin/branches/1/edit",
                "/admin/categories", "/admin/categories/1/edit", "/admin/products", "/admin/products/new",
                "/admin/products/1/edit", "/admin/inventory", "/admin/inventory?branchId=2&q=P01", "/profile"}) {
            mvc.perform(get(url).cookie(admin)).andExpect(status().isOk());
        }
    }

    @Test
    void staffAndManager_cannotManageCatalog() throws Exception {
        mvc.perform(get("/admin/products").cookie(as("staff.hn@fashion.vn"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/categories").cookie(as("manager.hn@fashion.vn"))).andExpect(status().isForbidden());
    }

    @Test
    void manager_seesOwnBranchInventoryEvenIfAskingOther() throws Exception {
        mvc.perform(get("/admin/inventory").param("branchId", "3").cookie(as("manager.hn@fashion.vn")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fashion Chain Hà Nội")))
                .andExpect(content().string(containsString("name=\"quantity\"")));
    }

    @Test
    void staff_inventoryReadOnly() throws Exception {
        mvc.perform(get("/admin/inventory").cookie(as("staff.hn@fashion.vn")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bạn chỉ có quyền xem")))
                .andExpect(content().string(not(containsString("name=\"quantity\""))));
        mvc.perform(post("/admin/inventory").with(csrf()).cookie(as("staff.hn@fashion.vn"))
                        .param("branchId", "1").param("variantId", "1").param("quantity", "99"))
                .andExpect(status().isForbidden());
    }

    @Test
    void manager_updateOwnBranchStock_otherBranchForbidden() throws Exception {
        mvc.perform(post("/admin/inventory").with(csrf()).cookie(as("manager.hn@fashion.vn"))
                        .param("branchId", "1").param("variantId", "1").param("quantity", "42"))
                .andExpect(status().is3xxRedirection());
        assertThat(inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().getQuantity()).isEqualTo(42);

        mvc.perform(post("/admin/inventory").with(csrf()).cookie(as("manager.hn@fashion.vn"))
                        .param("branchId", "3").param("variantId", "1").param("quantity", "42"))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_createBranch() throws Exception {
        long before = branchRepository.count();
        mvc.perform(post("/admin/branches").with(csrf()).cookie(as("admin@fashion.vn"))
                        .param("name", "Fashion Chain Cần Thơ").param("address", "1 Hòa Bình").param("phone", ""))
                .andExpect(redirectedUrl("/admin/branches?saved"));
        assertThat(branchRepository.count()).isEqualTo(before + 1);
    }

    @Test
    void admin_createBranch_invalid_showsErrors() throws Exception {
        mvc.perform(post("/admin/branches").with(csrf()).cookie(as("admin@fashion.vn"))
                        .param("name", "").param("address", "").param("phone", "abc"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Vui lòng nhập tên chi nhánh")));
    }

    @Test
    void admin_deactivateBranchWithOpenOrders_showsError() throws Exception {
        // chi nhánh 1 có đơn SHIPPING trong dữ liệu mẫu
        mvc.perform(post("/admin/branches/1/active").with(csrf()).cookie(as("admin@fashion.vn")).param("active", "false"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("còn đơn hàng chưa hoàn tất")));
    }

    @Test
    void admin_deleteCategoryWithProducts_showsError() throws Exception {
        mvc.perform(post("/admin/categories/1/delete").with(csrf()).cookie(as("admin@fashion.vn")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("đang có sản phẩm")));
    }

    @Test
    void admin_createProductWithoutImage() throws Exception {
        mvc.perform(multipart("/admin/products")
                        .file(new MockMultipartFile("image", "", "application/octet-stream", new byte[0]))
                        .with(csrf()).cookie(as("admin@fashion.vn"))
                        .param("name", "Áo len Test").param("categoryId", "6").param("price", "450000")
                        .param("active", "true").param("colors", "Kem").param("sizes", "M, L"))
                .andExpect(redirectedUrl("/admin/products?saved"));
        assertThat(productRepository.existsBySlug("ao-len-test")).isTrue();
    }

    @Test
    void admin_uploadNonImage_showsFormError() throws Exception {
        mvc.perform(multipart("/admin/products")
                        .file(new MockMultipartFile("image", "x.pdf", "application/pdf", new byte[10]))
                        .with(csrf()).cookie(as("admin@fashion.vn"))
                        .param("name", "Áo PDF").param("categoryId", "6").param("price", "1")
                        .param("colors", "Kem").param("sizes", "M"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chỉ chấp nhận file ảnh")));
        assertThat(productRepository.existsBySlug("ao-pdf")).isFalse();
    }
}
