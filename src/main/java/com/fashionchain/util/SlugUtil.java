package com.fashionchain.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;

public final class SlugUtil {

    private SlugUtil() {
    }

    /** "Áo Sơ mi Đẹp" -> "ao-so-mi-dep" */
    public static String slugify(String text) {
        String s = text.replace('đ', 'd').replace('Đ', 'D');
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        s = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return s.isEmpty() ? "item" : s;
    }

    /** Thêm -2, -3... nếu slug đã tồn tại. */
    public static String unique(String text, Predicate<String> exists) {
        String base = slugify(text);
        String slug = base;
        for (int i = 2; exists.test(slug); i++) {
            slug = base + "-" + i;
        }
        return slug;
    }
}
