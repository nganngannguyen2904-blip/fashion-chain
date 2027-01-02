package com.fashionchain.service;

import com.fashionchain.dto.ProductDetailView;
import com.fashionchain.dto.ProductForm;
import com.fashionchain.dto.UploadedImage;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.ProductVariant;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.repository.StoreBranchRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Chạy trên MySQL với dữ liệu mẫu, rollback sau mỗi test. Cloudinary được mock. */
@SpringBootTest
@Transactional
class ProductServiceTest {

    @Autowired ProductService productService;
    @Autowired ProductRepository productRepository;
    @Autowired BranchInventoryRepository inventoryRepository;
    @Autowired StoreBranchRepository branchRepository;
    @Autowired EntityManager em;
    @MockBean ImageService imageService;

    private static ProductForm form(String name, String colors, String sizes) {
        ProductForm f = new ProductForm();
        f.setName(name);
        f.setCategoryId(1L);
        f.setPrice(new BigDecimal("250000"));
        f.setDescription("Mô tả");
        f.setActive(true);
        f.setColors(colors);
        f.setSizes(sizes);
        return f;
    }

    private static final MockMultipartFile NO_FILE = new MockMultipartFile("image", new byte[0]);

    @Test
    void create_generatesVariantsAndZeroInventoryForAllBranches() {
        Product p = productService.create(form("Áo thun Test", "Đen, Trắng, Đen,", " s , m"), NO_FILE);
        em.flush();
        em.clear();

        Product saved = productService.getForEdit(p.getId());
        assertThat(saved.getSlug()).isEqualTo("ao-thun-test");
        assertThat(saved.getVariants()).extracting(v -> v.getColor() + "/" + v.getSize())
                .containsExactlyInAnyOrder("Đen/S", "Đen/M", "Trắng/S", "Trắng/M");
        assertThat(saved.getVariants()).extracting(ProductVariant::getSku).doesNotHaveDuplicates();

        var rows = inventoryRepository.findByVariantProductId(p.getId());
        assertThat(rows).hasSize(4 * (int) branchRepository.count()).allMatch(r -> r.getQuantity() == 0);
        verify(imageService, never()).upload(any(), any());
    }

    @Test
    void create_sameName_getsUniqueSlug() {
        Product p = productService.create(form("Áo thun Basic Cotton", "Đen", "M"), NO_FILE);
        assertThat(p.getSlug()).isEqualTo("ao-thun-basic-cotton-2");
    }

    @Test
    void create_withoutColorsOrSizes_throws() {
        assertThatThrownBy(() -> productService.create(form("X", " , ", "M"), NO_FILE)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> productService.create(form("X", "Đen", ""), NO_FILE)).isInstanceOf(BusinessException.class);
    }

    @Test
    void create_withImage_storesCloudinaryUrl() {
        MockMultipartFile img = new MockMultipartFile("image", "a.jpg", "image/jpeg", new byte[10]);
        when(imageService.upload(img, "products")).thenReturn(new UploadedImage("https://cdn/x.jpg", "fashion-chain/products/x"));
        Product p = productService.create(form("Áo có ảnh", "Đen", "M"), img);
        assertThat(p.getImageUrl()).isEqualTo("https://cdn/x.jpg");
        assertThat(p.getImagePublicId()).isEqualTo("fashion-chain/products/x");
    }

    @Test
    void update_newImage_deletesOldImage() {
        Product p = productService.create(form("Áo đổi ảnh", "Đen", "M"), NO_FILE);
        p.setImagePublicId("old-id");
        MockMultipartFile img = new MockMultipartFile("image", "b.jpg", "image/jpeg", new byte[10]);
        when(imageService.upload(img, "products")).thenReturn(new UploadedImage("https://cdn/new.jpg", "new-id"));

        productService.update(p.getId(), form("Áo đổi ảnh", "", ""), img);

        assertThat(productRepository.findById(p.getId()).orElseThrow().getImageUrl()).isEqualTo("https://cdn/new.jpg");
        verify(imageService).delete("old-id");
    }

    @Test
    void update_noNewImage_keepsOldImage() {
        Product p = productService.create(form("Áo giữ ảnh", "Đen", "M"), NO_FILE);
        p.setImageUrl("https://cdn/keep.jpg");
        productService.update(p.getId(), form("Áo giữ ảnh (sửa)", "", ""), NO_FILE);
        Product after = productRepository.findById(p.getId()).orElseThrow();
        assertThat(after.getImageUrl()).isEqualTo("https://cdn/keep.jpg");
        assertThat(after.getName()).isEqualTo("Áo giữ ảnh (sửa)");
        verify(imageService, never()).delete(any());
    }

    @Test
    void update_addsOnlyNewCombinations() {
        // Sản phẩm mẫu 1: Trắng/Đen x S/M/L = 6 biến thể
        productService.update(1L, form("Áo thun Basic Cotton", "Trắng, Be", "S"), NO_FILE);
        em.flush();
        em.clear();
        assertThat(productService.getForEdit(1L).getVariants()).hasSize(7)
                .anyMatch(v -> v.getColor().equals("Be") && v.getSize().equals("S"));
    }

    @Test
    void detail_seedProduct_hasStockPerBranch() {
        ProductDetailView view = productService.detail("ao-thun-basic-cotton");
        assertThat(view.colors()).containsExactly("Trắng", "Đen");
        assertThat(view.sizes()).containsExactly("S", "M", "L");
        var whiteM = view.variants().stream().filter(v -> v.id() == 2L).findFirst().orElseThrow();
        assertThat(whiteM.stockByBranch()).isEqualTo(Map.of(1L, 0, 2L, 0, 3L, 12));
        assertThat(whiteM.total()).isEqualTo(12);
    }

    @Test
    void detail_inactiveOrUnknown_notFound() {
        productService.setActive(1L, false);
        assertThatThrownBy(() -> productService.detail("ao-thun-basic-cotton")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> productService.detail("khong-ton-tai")).isInstanceOf(BusinessException.class);
    }
}
