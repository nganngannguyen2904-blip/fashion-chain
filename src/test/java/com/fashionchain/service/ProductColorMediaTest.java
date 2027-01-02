package com.fashionchain.service;

import com.fashionchain.dto.CartView;
import com.fashionchain.dto.ProductColorMediaView;
import com.fashionchain.dto.ProductDetailView;
import com.fashionchain.dto.ProductForm;
import com.fashionchain.dto.UploadedImage;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.ProductColor;
import com.fashionchain.entity.ProductImage;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.ProductColorRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.JwtService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Kiểm thử toàn diện hệ thống đổi hình ảnh theo màu sắc tổng quát cho mọi sản phẩm:
 * - Sản phẩm 1 màu, nhiều màu, nhiều ảnh/màu, thêm màu bất kỳ mới không cần sửa code.
 * - Fallback chặt chẽ khi màu chưa có ảnh (không bao giờ lấy ảnh màu khác).
 * - Hai sản phẩm cùng tên màu hoàn toàn độc lập ở Detail, Card Swatch, Quick View và Giỏ hàng.
 * - Upload Cloudinary, chọn ảnh chính, đổi thứ tự hiển thị, xóa ảnh và giữ ?color= khi reload trang.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductColorMediaTest {

    @Autowired ProductService productService;
    @Autowired ProductColorService colorService;
    @Autowired ProductColorRepository colorRepository;
    @Autowired CartService cartService;
    @Autowired BranchInventoryRepository inventoryRepository;
    @Autowired UserRepository userRepository;
    @Autowired JwtService jwtService;
    @Autowired MockMvc mvc;
    @MockBean ImageService imageService;

    private Cookie as(String email) {
        return new Cookie(AuthCookies.ACCESS, jwtService.generateAccessToken(userRepository.findByEmail(email).orElseThrow()));
    }

    private static ProductForm newProductForm(String name, String colors, String sizes) {
        ProductForm f = new ProductForm();
        f.setName(name);
        f.setCategoryId(1L);
        f.setPrice(new BigDecimal("350000"));
        f.setColors(colors);
        f.setSizes(sizes);
        f.setActive(true);
        return f;
    }

    @Test
    void singleColorProduct_andDynamicNewColorAddedWithoutCodeChange() {
        // 1. Tạo sản phẩm chỉ có 1 màu bất kỳ: "Tím Pastel"
        Product p = productService.create(newProductForm("Áo Len Tím", "Tím Pastel", "S, M"), null);
        p.setImageUrl("https://cdn.test/general-ao-len.jpg");

        ProductColorMediaView.ProductMedia media = colorService.buildProductMedia(p);
        assertThat(media.colors()).hasSize(1);
        assertThat(media.colors().get(0).name()).isEqualTo("Tím Pastel");
        assertThat(media.colors().get(0).code()).isEqualTo("tim-pastel");
        assertThat(media.colors().get(0).usingFallback()).isTrue();
        assertThat(media.colors().get(0).primaryImageUrl()).isEqualTo("https://cdn.test/general-ao-len.jpg");

        // 2. ADMIN thêm màu mới bất kỳ "Cam Đất" -> hệ thống tự động tạo ProductColor mới
        ProductForm update = ProductForm.from(p);
        update.setColors("Cam Đất");
        update.setSizes("M");
        productService.update(p.getId(), update, null);

        Product reloaded = productService.getForEdit(p.getId());
        ProductColorMediaView.ProductMedia after = colorService.buildProductMedia(reloaded);
        assertThat(after.colors()).extracting(ProductColorMediaView.ColorGroup::name)
                .containsExactly("Tím Pastel", "Cam Đất");
    }

    @Test
    void multiColorMultiImage_strictFallback_neverStealsOtherColorsImage() {
        Product p = productService.create(newProductForm("Sơ Mi Đa Màu", "Đỏ Đô, Xanh Ngọc, Vàng Mù Tạt", "M, L"), null);
        p.setImageUrl("https://cdn.test/somi-general.jpg");
        List<ProductColor> colors = colorRepository.findByProductIdOrderBySortOrderAscIdAsc(p.getId());
        ProductColor red = colors.get(0);
        ProductColor teal = colors.get(1);
        ProductColor mustard = colors.get(2);

        // Upload nhiều ảnh cho màu Đỏ Đô qua Cloudinary mock
        MockMultipartFile f1 = new MockMultipartFile("files", "red1.jpg", "image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0});
        MockMultipartFile f2 = new MockMultipartFile("files", "red2.jpg", "image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1});
        when(imageService.upload(any(), anyString()))
                .thenReturn(new UploadedImage("https://cdn.test/red-1.jpg", "pub-red-1"))
                .thenReturn(new UploadedImage("https://cdn.test/red-2.jpg", "pub-red-2"));

        List<ProductImage> uploaded = colorService.uploadColorImages(p.getId(), red.getId(), new MockMultipartFile[]{f1, f2});
        assertThat(uploaded).hasSize(2);
        assertThat(uploaded.get(0).isPrimaryImage()).isTrue();
        assertThat(uploaded.get(1).isPrimaryImage()).isFalse();

        // Đổi ảnh đại diện màu Đỏ Đô sang ảnh 2 + đổi thứ tự
        colorService.setColorPrimaryImage(p.getId(), red.getId(), uploaded.get(1).getId());
        colorService.updateImageSortOrder(p.getId(), uploaded.get(0).getId(), 5);

        // Thêm 1 ảnh cho màu Xanh Ngọc; giữ nguyên Vàng Mù Tạt CHƯA CÓ ẢNH
        colorService.addColorImageByUrl(p.getId(), teal.getId(), "https://cdn.test/teal-1.jpg");

        ProductColorMediaView.ProductMedia media = colorService.buildProductMedia(productService.getForEdit(p.getId()));
        var redGroup = media.colors().stream().filter(c -> c.id().equals(red.getId())).findFirst().orElseThrow();
        var tealGroup = media.colors().stream().filter(c -> c.id().equals(teal.getId())).findFirst().orElseThrow();
        var mustardGroup = media.colors().stream().filter(c -> c.id().equals(mustard.getId())).findFirst().orElseThrow();

        // Đỏ Đô: ảnh 2 là primary, đủ 2 thumbnail riêng
        assertThat(redGroup.hasColorImages()).isTrue();
        assertThat(redGroup.usingFallback()).isFalse();
        assertThat(redGroup.primaryImageUrl()).isEqualTo("https://cdn.test/red-2.jpg");
        assertThat(redGroup.resolvedImages()).extracting(ProductColorMediaView.ImageItem::url)
                .containsExactly("https://cdn.test/red-2.jpg", "https://cdn.test/red-1.jpg");

        // Xanh Ngọc: giữ nguyên ảnh đại diện của Xanh Ngọc (không bị ảnh hưởng khi đổi primary của Đỏ Đô)
        assertThat(tealGroup.primaryImageUrl()).isEqualTo("https://cdn.test/teal-1.jpg");
        assertThat(tealGroup.hasPrimaryImage()).isTrue();

        // Vàng Mù Tạt (chưa có ảnh): PHẢI dùng ảnh chung dự phòng, KHÔNG BAO GIỜ lấy ảnh Đỏ Đô hoặc Xanh Ngọc!
        assertThat(mustardGroup.hasColorImages()).isFalse();
        assertThat(mustardGroup.usingFallback()).isTrue();
        assertThat(mustardGroup.primaryImageUrl()).isEqualTo("https://cdn.test/somi-general.jpg");
        assertThat(mustardGroup.resolvedImages()).extracting(ProductColorMediaView.ImageItem::url)
                .containsExactly("https://cdn.test/somi-general.jpg");

        // Xóa ảnh primary của Đỏ Đô -> ảnh còn lại tự động trở thành primary và gọi imageService.delete
        colorService.deleteColorImage(p.getId(), red.getId(), uploaded.get(1).getId());
        verify(imageService).delete("pub-red-2");
        ProductColorMediaView.ProductMedia afterDel = colorService.buildProductMedia(productService.getForEdit(p.getId()));
        var redAfter = afterDel.colors().stream().filter(c -> c.id().equals(red.getId())).findFirst().orElseThrow();
        assertThat(redAfter.primaryImageUrl()).isEqualTo("https://cdn.test/red-1.jpg");
        assertThat(redAfter.hasPrimaryImage()).isTrue();
    }

    @Test
    void twoProductsWithSameColorName_neverCollideInGalleryOrCart() {
        Product p1 = productService.getForEdit(1L); // Áo thun Basic Cotton (có màu Đen, Trắng)
        Product p2 = productService.getForEdit(2L); // Áo thun Oversize Graphic (có màu Đen, Xám)
        colorService.syncColorsForProduct(p1);
        colorService.syncColorsForProduct(p2);

        ProductColor p1Black = colorRepository.findByProductIdAndColorCode(1L, "den").orElseThrow();
        ProductColor p1White = colorRepository.findByProductIdAndColorCode(1L, "trang").orElseThrow();
        ProductColor p2Black = colorRepository.findByProductIdAndColorCode(2L, "den").orElseThrow();

        colorService.addColorImageByUrl(1L, p1Black.getId(), "https://cdn.test/p1-black.jpg");
        colorService.addColorImageByUrl(1L, p1White.getId(), "https://cdn.test/p1-white.jpg");
        colorService.addColorImageByUrl(2L, p2Black.getId(), "https://cdn.test/p2-black.jpg");

        // Đảm bảo tồn kho đủ cho 3 biến thể: v4 (p1 Đen/S), v1 (p1 Trắng/S), v7 (p2 Đen/S)
        inventoryRepository.findByVariantIdAndBranchId(4L, 1L).orElseThrow().setQuantity(10);
        inventoryRepository.findByVariantIdAndBranchId(1L, 1L).orElseThrow().setQuantity(10);
        inventoryRepository.findByVariantIdAndBranchId(7L, 1L).orElseThrow().setQuantity(10);

        cartService.addItem(7L, 4L, 1, 1L); // p1 Đen
        cartService.addItem(7L, 1L, 1, 1L); // p1 Trắng
        cartService.addItem(7L, 7L, 1, 1L); // p2 Đen

        CartView cart = cartService.view(7L);
        assertThat(cart.lines()).extracting(l -> l.variantId() + "|" + l.imageUrl())
                .containsExactlyInAnyOrder(
                        "4|https://cdn.test/p1-black.jpg",
                        "1|https://cdn.test/p1-white.jpg",
                        "7|https://cdn.test/p2-black.jpg"
                );
    }

    @Test
    void webEndpoints_detailWithColorQueryParam_quickView_andAdminColorUpload() throws Exception {
        Product p = productService.getForEdit(24L); // Áo Blazer Basic (Be, Đen)
        colorService.syncColorsForProduct(p);
        ProductColor beige = colorRepository.findByProductIdAndColorCode(24L, "be").orElseThrow();
        ProductColor black = colorRepository.findByProductIdAndColorCode(24L, "den").orElseThrow();

        // Admin thêm ảnh cho màu Be và màu Đen qua HTTP endpoint
        Cookie admin = as("admin@fashion.vn");
        mvc.perform(post("/admin/products/24/colors/" + beige.getId() + "/images/url")
                        .with(csrf()).cookie(admin).param("imageUrl", "https://cdn.test/blazer-beige-1.jpg"))
                .andExpect(redirectedUrl("/admin/products/24/edit#color-" + beige.getId()));
        mvc.perform(post("/admin/products/24/colors/" + black.getId() + "/images/url")
                        .with(csrf()).cookie(admin).param("imageUrl", "https://cdn.test/blazer-black-1.jpg"))
                .andExpect(redirectedUrl("/admin/products/24/edit#color-" + black.getId()));
        mvc.perform(post("/admin/products/24/colors/" + beige.getId() + "/hex")
                        .with(csrf()).cookie(admin).param("hexCode", "#D8C8B4"))
                .andExpect(redirectedUrl("/admin/products/24/edit#color-" + beige.getId()));

        // Trang Admin edit hiển thị đầy đủ bộ quản lý ảnh theo màu
        mvc.perform(get("/admin/products/24/edit").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://cdn.test/blazer-beige-1.jpg")))
                .andExpect(content().string(containsString("https://cdn.test/blazer-black-1.jpg")));

        // Trang chi tiết sản phẩm khi reload với ?color=be render ngay ảnh màu Be trên SSR & nạp đầy đủ COLOR_MEDIA
        mvc.perform(get("/products/ao-blazer-basic").param("color", "be"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("product-color-gallery.js")))
                .andExpect(content().string(containsString("src=\"https://cdn.test/blazer-beige-1.jpg\"")))
                .andExpect(content().string(containsString("blazer-black-1.jpg")));

        // Quick View API trả về colorMedia với ảnh theo từng màu
        mvc.perform(get("/api/products/ao-blazer-basic/quick-view"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.colorMedia.colors.length()").value(2))
                .andExpect(jsonPath("$.colorMedia.colors[0].hasColorImages").value(true))
                .andExpect(jsonPath("$.colorMedia.colors[0].primaryImageUrl").value("https://cdn.test/blazer-black-1.jpg"))
                .andExpect(jsonPath("$.colorMedia.colors[1].primaryImageUrl").value("https://cdn.test/blazer-beige-1.jpg"));
    }

    @Test
    void raglanRed3ImagesAndGrey4Images_unicodeQueryParams_andAdminColorMediaOverview() throws Exception {
        Product raglan = productService.getForEdit(4L); // Áo thun Raglan Thể thao (Xám, Đỏ)
        colorService.syncColorsForProduct(raglan);
        ProductColor grey = colorRepository.findByProductIdAndColorCode(4L, "xam").orElseThrow();
        ProductColor red = colorRepository.findByProductIdAndColorCode(4L, "do").orElseThrow();

        // Màu Xám: 4 ảnh; Màu Đỏ: 3 ảnh
        for (int i = 1; i <= 4; i++) {
            colorService.addColorImageByUrl(4L, grey.getId(), "https://cdn.test/raglan-grey-" + i + ".jpg");
        }
        for (int i = 1; i <= 3; i++) {
            colorService.addColorImageByUrl(4L, red.getId(), "https://cdn.test/raglan-red-" + i + ".jpg");
        }

        // ProductDetailView trả trực tiếp colorMedia đủ 4 ảnh Xám & 3 ảnh Đỏ, tách biệt tuyệt đối
        ProductDetailView detail = productService.detail("ao-thun-raglan-the-thao");
        assertThat(detail.colorMedia()).isNotNull();
        var greyGroup = detail.colorMedia().colors().stream().filter(c -> c.code().equals("xam")).findFirst().orElseThrow();
        var redGroup = detail.colorMedia().colors().stream().filter(c -> c.code().equals("do")).findFirst().orElseThrow();
        assertThat(greyGroup.resolvedImages()).hasSize(4);
        assertThat(redGroup.resolvedImages()).hasSize(3);
        assertThat(greyGroup.usingFallback()).isFalse();
        assertThat(redGroup.usingFallback()).isFalse();

        // Reload với ?color=do, ?color=Đỏ, ?color=xam, ?color=Xám đều render đúng ảnh chính của màu đó
        mvc.perform(get("/products/ao-thun-raglan-the-thao").param("color", "do"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("src=\"https://cdn.test/raglan-red-1.jpg\"")));
        mvc.perform(get("/products/ao-thun-raglan-the-thao").param("color", "Đỏ"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("src=\"https://cdn.test/raglan-red-1.jpg\"")));
        mvc.perform(get("/products/ao-thun-raglan-the-thao").param("color", "Xám"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("src=\"https://cdn.test/raglan-grey-1.jpg\"")));

        // Trang sửa sản phẩm Admin hiển thị đủ 4 ảnh màu Xám và 3 ảnh màu Đỏ
        Cookie admin = as("admin@fashion.vn");
        mvc.perform(get("/admin/products/4/edit").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("raglan-grey-4.jpg")))
                .andExpect(content().string(containsString("raglan-red-3.jpg")));
    }

    @Test
    void adminAddsNewColorWithoutSizes_reusesExistingSizesAndDeduplicatesUnicodeCase() {
        Product p = productService.getForEdit(4L);
        ProductForm update = ProductForm.from(p);
        // Nhập màu mới có trùng hoa/thường & khoảng trắng thừa, bỏ trống ô sizes
        update.setColors("Tím  Than , tím than,  TÍM THAN ");
        update.setSizes("");
        productService.update(4L, update, null);

        Product reloaded = productService.getForEdit(4L);
        ProductColorMediaView.ProductMedia media = colorService.buildProductMedia(reloaded);
        assertThat(media.colors()).extracting(ProductColorMediaView.ColorGroup::code)
                .containsExactly("xam", "do", "tim-than");
        var newColor = media.colors().stream().filter(c -> c.code().equals("tim-than")).findFirst().orElseThrow();
        assertThat(newColor.variantCount()).isEqualTo(3); // tự động kế thừa 3 size S, M, L hiện có
    }

    @Test
    void uploadFailure_redirectsWithErrorAndDoesNotSaveCorruptedRow() throws Exception {
        Product p = productService.getForEdit(4L);
        colorService.syncColorsForProduct(p);
        ProductColor red = colorRepository.findByProductIdAndColorCode(4L, "do").orElseThrow();

        when(imageService.upload(any(), anyString())).thenThrow(new BusinessException("Upload ảnh thất bại, vui lòng thử lại"));
        MockMultipartFile file = new MockMultipartFile("files", "broken.jpg", "image/jpeg",
                new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0});

        Cookie admin = as("admin@fashion.vn");
        mvc.perform(multipart("/admin/products/4/colors/" + red.getId() + "/images")
                        .file(file).with(csrf()).cookie(admin))
                .andExpect(redirectedUrl("/admin/products/4/edit#color-" + red.getId()))
                .andExpect(flash().attributeExists("colorUploadError"));

        ProductColorMediaView.ProductMedia after = colorService.buildProductMedia(productService.getForEdit(4L));
        var redGroup = after.colors().stream().filter(c -> c.id().equals(red.getId())).findFirst().orElseThrow();
        assertThat(redGroup.hasColorImages()).isFalse();
    }
}
