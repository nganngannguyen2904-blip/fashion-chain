package com.fashionchain.util;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SlugUtilTest {

    @Test
    void slugify_vietnamese() {
        assertThat(SlugUtil.slugify("  Áo Sơ mi Đẹp  & Rẻ!! ")).isEqualTo("ao-so-mi-dep-re");
        assertThat(SlugUtil.slugify("Quần jeans Rách gối")).isEqualTo("quan-jeans-rach-goi");
    }

    @Test
    void slugify_onlySymbols_fallsBack() {
        assertThat(SlugUtil.slugify("@@@")).isEqualTo("item");
    }

    @Test
    void unique_appendsCounter() {
        Set<String> taken = Set.of("ao-thun", "ao-thun-2");
        assertThat(SlugUtil.unique("Áo thun", taken::contains)).isEqualTo("ao-thun-3");
        assertThat(SlugUtil.unique("Áo khoác", taken::contains)).isEqualTo("ao-khoac");
    }
}
