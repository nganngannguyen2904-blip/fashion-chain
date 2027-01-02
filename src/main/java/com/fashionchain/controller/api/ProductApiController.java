package com.fashionchain.controller.api;

import com.fashionchain.dto.ProductColorMediaView;
import com.fashionchain.dto.ProductDetailView;
import com.fashionchain.service.ProductColorService;
import com.fashionchain.service.ProductService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductApiController {

    private final ProductService productService;
    private final ProductColorService productColorService;

    public ProductApiController(ProductService productService, ProductColorService productColorService) {
        this.productService = productService;
        this.productColorService = productColorService;
    }

    @GetMapping("/suggest")
    public List<Suggestion> suggest(@RequestParam(defaultValue = "") String q) {
        return productService.suggest(q).stream()
                .map(p -> new Suggestion(p.getId(), p.getName(), p.getSlug(), p.getPrice(),
                        p.getImageUrl(), p.getCategory().getName()))
                .toList();
    }

    @GetMapping("/{slug}/quick-view")
    public QuickViewResponse quickView(@PathVariable String slug) {
        ProductDetailView view = productService.detail(slug);
        var p = view.product();
        var colorMedia = productColorService.buildProductMedia(p);
        var images = colorMedia.generalImages().stream().map(ProductColorMediaView.ImageItem::url).toList();
        return new QuickViewResponse(p.getId(), p.getName(), p.getSlug(), p.getCategory().getName(),
                p.getPrice(), p.getOriginalPrice(), p.getDescription(), p.getMaterial(),
                p.getImageUrl(), images, view.colors(), view.sizes(), view.variants(), colorMedia);
    }

    public record Suggestion(Long id, String name, String slug, BigDecimal price, String imageUrl, String categoryName) {}

    public record QuickViewResponse(Long id, String name, String slug, String categoryName,
                                    BigDecimal price, BigDecimal originalPrice, String description, String material,
                                    String imageUrl, List<String> images, List<String> colors, List<String> sizes,
                                    List<ProductDetailView.VariantStock> variants,
                                    ProductColorMediaView.ProductMedia colorMedia) {}
}
