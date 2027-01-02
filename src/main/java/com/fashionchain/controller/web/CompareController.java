package com.fashionchain.controller.web;

import com.fashionchain.service.ProductCompareService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Duration;
import java.util.*;

@Controller
@RequestMapping("/compare")
public class CompareController {

    public static final String COOKIE_NAME = "FC_COMPARE";

    private final ProductCompareService compareService;

    public CompareController(ProductCompareService compareService) {
        this.compareService = compareService;
    }

    @GetMapping
    public String index(@RequestParam(required = false) String ids,
                        @CookieValue(name = COOKIE_NAME, required = false) String cookieVal,
                        Model model) {
        List<Long> idList = parseIds(StringUtils.hasText(ids) ? ids : cookieVal);
        model.addAttribute("compareView", compareService.compare(idList));
        return "experience/compare";
    }

    @PostMapping("/add")
    public String add(@RequestParam Long productId,
                      @RequestParam(required = false) String back,
                      @CookieValue(name = COOKIE_NAME, required = false) String cookieVal,
                      HttpServletResponse response,
                      RedirectAttributes ra) {
        List<Long> current = new ArrayList<>(parseIds(cookieVal));
        if (!current.contains(productId)) {
            if (current.size() >= ProductCompareService.MAX_COMPARE) {
                ra.addFlashAttribute("error", "Chỉ có thể so sánh tối đa " + ProductCompareService.MAX_COMPARE + " sản phẩm cùng lúc.");
            } else {
                current.add(productId);
                writeCookie(response, current);
                ra.addFlashAttribute("toast", "Đã thêm sản phẩm vào danh sách so sánh (" + current.size() + "/" + ProductCompareService.MAX_COMPARE + ")");
            }
        } else {
            ra.addFlashAttribute("toast", "Sản phẩm đã có trong danh sách so sánh");
        }
        if (StringUtils.hasText(back) && back.startsWith("/") && !back.startsWith("//")) {
            return "redirect:" + back;
        }
        return "redirect:/compare";
    }

    @PostMapping("/remove")
    public String remove(@RequestParam Long productId,
                         @CookieValue(name = COOKIE_NAME, required = false) String cookieVal,
                         HttpServletResponse response) {
        List<Long> current = new ArrayList<>(parseIds(cookieVal));
        current.remove(productId);
        writeCookie(response, current);
        return "redirect:/compare";
    }

    @PostMapping("/clear")
    public String clear(HttpServletResponse response) {
        writeCookie(response, List.of());
        return "redirect:/compare";
    }

    private List<Long> parseIds(String raw) {
        if (!StringUtils.hasText(raw)) return List.of();
        List<Long> out = new ArrayList<>();
        for (String part : raw.split("[,|]")) {
            try {
                long v = Long.parseLong(part.trim());
                if (v > 0 && !out.contains(v)) out.add(v);
            } catch (NumberFormatException ignored) {}
        }
        return out;
    }

    private void writeCookie(HttpServletResponse response, List<Long> ids) {
        String joined = ids.stream().map(String::valueOf).reduce((a, b) -> a + "," + b).orElse("");
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, joined)
                .path("/")
                .maxAge(ids.isEmpty() ? Duration.ZERO : Duration.ofDays(7))
                .sameSite("Lax")
                .build();
        response.addHeader("Set-Cookie", cookie.toString());
    }
}
