package com.fashionchain.web;

import com.fashionchain.dto.ProductFilter;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.enums.ProductGender;
import com.fashionchain.entity.enums.ProductStyle;
import com.fashionchain.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Bộ lọc trang sản phẩm: chi nhánh, giá, size, màu, sắp xếp. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductFilterTest {

    @Autowired ProductService productService;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private List<Product> run(ProductFilter f) {
        return productService.filter(f, PageRequest.of(0, 50)).getContent();
    }

    private static ProductFilter f(Long branch, Long min, Long max, String size, String color, String sort) {
        return ProductFilter.of(null, null, branch, min == null ? null : BigDecimal.valueOf(min),
                max == null ? null : BigDecimal.valueOf(max), size, color, sort);
    }

    @Test
    void priceRange_andPriceSort() {
        List<Product> r = run(f(null, 300_000L, 400_000L, null, null, "priceAsc"));
        assertThat(r).isNotEmpty().allSatisfy(p -> assertThat(p.getPrice()).isBetween(new BigDecimal("300000"), new BigDecimal("400000")));
        assertThat(r).extracting(Product::getPrice).isSortedAccordingTo(BigDecimal::compareTo);
        List<BigDecimal> desc = run(f(null, null, null, null, null, "priceDesc")).stream().map(Product::getPrice).toList();
        assertThat(desc.get(0)).isEqualByComparingTo("899000");
    }

    @Test
    void bestSellerSort_putsMostSoldFirst() {
        Product first = run(f(null, null, null, null, null, "sold")).get(0);
        assertThat(productService.cardStats(List.of(first)).sold(first.getId())).isEqualTo(2);
    }

    @Test
    void sizeColorBranch_onlyProductsWithThatVariantInStockThere() {
        // Basic Cotton Trắng/M chỉ còn ở TP.HCM (dữ liệu mẫu)
        jdbc.update("update branch_inventory set quantity = 0 where branch_id = 1 and variant_id in (select id from product_variants where size = 'M' and color = 'Trắng')");
        List<Product> hn = run(f(1L, null, null, "M", "Trắng", null));
        assertThat(hn).isEmpty();
        List<Product> hcm = run(f(3L, null, null, "M", "Trắng", null));
        assertThat(hcm).extracting(Product::getSlug).contains("ao-thun-basic-cotton");
    }

    @Test
    void page_rendersFilters_andKeepsThemInLinks() throws Exception {
        mvc.perform(get("/products?sort=priceAsc&size=M&minPrice=200000"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Giá thấp → cao")))
                .andExpect(content().string(containsString("Xanh navy")))
                .andExpect(content().string(containsString("size=M")));
    }

    @Test
    void style_onlyThatStyle_andCombinesWithOtherFilters() throws Exception {
        jdbc.update("update products set style = 'OFFICE' where id in (5, 6, 13)");
        ProductFilter office = new ProductFilter(null, null, null, null, null, null, null, "new", null, null, ProductStyle.OFFICE, null);
        assertThat(run(office)).extracting(Product::getId).containsExactly(13L, 6L, 5L);
        ProductFilter officeShirts = new ProductFilter(null, 2L, null, null, null, null, null, "new", null, null, ProductStyle.OFFICE, null);
        assertThat(run(officeShirts)).extracting(Product::getId).containsExactly(6L, 5L);
        mvc.perform(get("/products?style=OFFICE&sort=priceAsc"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Công sở")))
                .andExpect(content().string(containsString("style=OFFICE")));
    }

    @Test
    void gender_filtersMenWomenAndUnisex() throws Exception {
        jdbc.update("update products set gender = 'MALE' where id = 5");
        jdbc.update("update products set gender = 'FEMALE' where id = 17");
        jdbc.update("update products set gender = 'UNISEX' where id = 1");

        ProductFilter men = new ProductFilter(null, null, null, null, null, null, null, "new", null, null, null, ProductGender.MALE);
        assertThat(run(men)).extracting(Product::getId).contains(5L, 1L).doesNotContain(17L);

        ProductFilter women = new ProductFilter(null, null, null, null, null, null, null, "new", null, null, null, ProductGender.FEMALE);
        assertThat(run(women)).extracting(Product::getId).contains(17L, 1L).doesNotContain(5L);

        mvc.perform(get("/products?gender=MALE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thời trang Nam")));
        mvc.perform(get("/products?gender=FEMALE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thời trang Nữ")));
    }
}
