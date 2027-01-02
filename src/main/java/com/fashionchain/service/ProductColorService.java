package com.fashionchain.service;

import com.fashionchain.dto.ColorSwatchView;
import com.fashionchain.dto.ProductColorMediaView;
import com.fashionchain.dto.ProductColorMediaView.ColorGroup;
import com.fashionchain.dto.ProductColorMediaView.ImageItem;
import com.fashionchain.dto.ProductColorMediaView.ProductMedia;
import com.fashionchain.dto.UploadedImage;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.ProductColor;
import com.fashionchain.entity.ProductImage;
import com.fashionchain.entity.ProductVariant;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.ProductColorRepository;
import com.fashionchain.repository.ProductImageRepository;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.repository.ProductVariantRepository;
import com.fashionchain.util.SlugUtil;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Dịch vụ quản lý màu sắc động và hình ảnh theo từng màu cho TẤT CẢ sản phẩm.
 * - Không hardcode bất kỳ tên màu hay sản phẩm nào.
 * - Màu được chuẩn hóa tự động theo (product_id, color_code = slugify(display_name)) từ ProductVariant.
 * - Fallback chặt chẽ: ảnh riêng của màu -> ảnh chung của sản phẩm -> placeholder (không bao giờ lấy ảnh màu khác / sản phẩm khác).
 */
@Service
public class ProductColorService {

    public static final String PLACEHOLDER = "/images/no-image.svg";

    private final ProductRepository productRepository;
    private final ProductColorRepository colorRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;
    private final ImageService imageService;

    public ProductColorService(ProductRepository productRepository,
                               ProductColorRepository colorRepository,
                               ProductVariantRepository variantRepository,
                               ProductImageRepository imageRepository,
                               ImageService imageService) {
        this.productRepository = productRepository;
        this.colorRepository = colorRepository;
        this.variantRepository = variantRepository;
        this.imageRepository = imageRepository;
        this.imageService = imageService;
    }

    /**
     * Đồng bộ danh sách ProductColor từ các ProductVariant hiện có của một sản phẩm.
     * Tự động liên kết ProductVariant.productColor và các ProductImage đã gắn tên màu tương ứng.
     */
    @Transactional
    public List<ProductColor> syncColorsForProduct(Product product) {
        List<ProductColor> existing = colorRepository.findByProductIdOrderBySortOrderAscIdAsc(product.getId());
        Map<String, ProductColor> byCode = new LinkedHashMap<>();
        for (ProductColor c : existing) {
            byCode.put(c.getColorCode(), c);
        }

        int nextSort = existing.size();
        boolean changed = false;
        List<ProductVariant> variants = product.getVariants();
        for (ProductVariant v : variants) {
            String displayName = cleanDisplayName(v.getColor());
            if (displayName.isEmpty()) continue;
            String code = normalizeCode(displayName);
            ProductColor pc = byCode.get(code);
            if (pc == null) {
                pc = new ProductColor();
                pc.setProduct(product);
                pc.setColorCode(code);
                pc.setDisplayName(displayName);
                pc.setSortOrder(nextSort++);
                pc.setActive(true);
                pc = colorRepository.save(pc);
                byCode.put(code, pc);
                changed = true;
            }
            if (!displayName.equals(v.getColor()) || v.getProductColor() == null
                    || !Objects.equals(v.getProductColor().getId(), pc.getId())) {
                v.setColor(pc.getDisplayName());
                v.setProductColor(pc);
                changed = true;
            }
        }
        if (changed) {
            variantRepository.saveAll(variants);
        }

        // Tự động liên kết các ProductImage cũ có cột color text khớp với colorCode của sản phẩm này
        List<ProductImage> productImages = imageRepository.findByProductIdOrderByPrimaryImageDescSortOrderAscIdAsc(product.getId());
        for (ProductImage img : productImages) {
            if (img.getProductColor() == null && StringUtils.hasText(img.getColor())) {
                ProductColor matched = byCode.get(normalizeCode(img.getColor()));
                if (matched != null) {
                    img.setProductColor(matched);
                    img.setColor(matched.getDisplayName());
                    imageRepository.save(img);
                }
            }
        }
        return new ArrayList<>(byCode.values());
    }

    /** Đồng bộ toàn bộ sản phẩm hiện có trong CSDL (chạy idempotent khi khởi động). */
    @Transactional
    public void syncAllProducts() {
        List<Product> products = productRepository.findAll();
        for (Product p : products) {
            Product full = productRepository.findWithVariantsById(p.getId()).orElse(null);
            if (full != null) {
                syncColorsForProduct(full);
            }
        }
    }

    /** Xây dựng đầy đủ cấu trúc ảnh theo màu + ảnh dự phòng cho 1 sản phẩm (dùng ở Detail, QuickView và Admin). */
    @Transactional
    public ProductMedia buildProductMedia(Product product) {
        List<ProductColor> colors = colorRepository.findByProductIdAndActiveTrueOrderBySortOrderAscIdAsc(product.getId());
        if (colors.isEmpty() && !product.getVariants().isEmpty()) {
            colors = syncColorsForProduct(product);
        }
        List<ProductImage> allImages = imageRepository
                .findByProductIdAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(product.getId());

        // Đếm số biến thể theo từng màu của chính sản phẩm này
        Map<Long, Integer> variantCountByColorId = new HashMap<>();
        Map<String, Integer> variantCountByCode = new HashMap<>();
        for (ProductVariant v : product.getVariants()) {
            if (v.getProductColor() != null) {
                variantCountByColorId.merge(v.getProductColor().getId(), 1, Integer::sum);
            }
            variantCountByCode.merge(normalizeCode(v.getColor()), 1, Integer::sum);
        }

        // Ảnh chung (productColor == null) -> chỉ dùng làm fallback cho chính sản phẩm này
        List<ImageItem> generalImages = allImages.stream()
                .filter(i -> i.getProductColor() == null)
                .map(ProductColorService::toItem)
                .collect(Collectors.toCollection(ArrayList::new));

        String fallbackUrl = !generalImages.isEmpty()
                ? generalImages.get(0).url()
                : (StringUtils.hasText(product.getImageUrl()) ? product.getImageUrl() : PLACEHOLDER);

        if (generalImages.isEmpty() && StringUtils.hasText(product.getImageUrl())) {
            generalImages.add(new ImageItem(null, product.getImageUrl(), 0, true));
        }

        // Nhóm ảnh riêng theo đúng product_color_id
        Map<Long, List<ProductImage>> imagesByColorId = allImages.stream()
                .filter(i -> i.getProductColor() != null)
                .collect(Collectors.groupingBy(i -> i.getProductColor().getId(), LinkedHashMap::new, Collectors.toList()));

        List<ColorGroup> colorGroups = new ArrayList<>();
        for (ProductColor c : colors) {
            List<ProductImage> raw = imagesByColorId.getOrDefault(c.getId(), List.of());
            List<ImageItem> ownItems = raw.stream().map(ProductColorService::toItem).toList();
            boolean hasOwn = !ownItems.isEmpty();
            boolean hasPrimary = raw.stream().anyMatch(ProductImage::isPrimaryImage);

            // Quy tắc Fallback chặt chẽ: có ảnh riêng -> dùng ảnh riêng; chưa có -> dùng ảnh chung của sản phẩm (KHÔNG bao giờ dùng ảnh màu khác)
            List<ImageItem> resolved = hasOwn ? ownItems : generalImages;
            String primaryUrl = hasOwn ? ownItems.get(0).url() : fallbackUrl;
            int vCount = variantCountByColorId.getOrDefault(c.getId(),
                    variantCountByCode.getOrDefault(c.getColorCode(), 0));

            colorGroups.add(new ColorGroup(
                    c.getId(), c.getColorCode(), c.getDisplayName(), c.getHexCode(), c.getSortOrder(),
                    vCount, hasOwn, hasPrimary, primaryUrl, ownItems, resolved, !hasOwn));
        }

        return new ProductMedia(product.getId(), fallbackUrl, generalImages, colorGroups);
    }

    /**
     * Nạp hàng loạt danh sách swatch màu + ảnh đại diện của từng màu cho tập sản phẩm (Trang chủ, Danh sách, Wishlist).
     * Chỉ tốn 2 truy vấn DB cho cả trang (không N+1).
     */
    @Transactional(readOnly = true)
    public Map<Long, List<ColorSwatchView>> swatchesForProducts(Collection<Product> products) {
        if (products == null || products.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = products.stream().map(Product::getId).distinct().toList();
        Map<Long, Product> productMap = products.stream()
                .collect(Collectors.toMap(Product::getId, p -> p, (a, b) -> a));

        Map<Long, List<ProductColor>> colorsByProduct = colorRepository
                .findByProductIdInAndActiveTrueOrderBySortOrderAscIdAsc(ids).stream()
                .collect(Collectors.groupingBy(c -> c.getProduct().getId(), LinkedHashMap::new, Collectors.toList()));

        Map<Long, List<ProductImage>> imagesByProduct = imageRepository
                .findByProductIdInAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(ids).stream()
                .collect(Collectors.groupingBy(i -> i.getProduct().getId()));

        Map<Long, List<ColorSwatchView>> result = new HashMap<>();
        for (Long pid : ids) {
            Product p = productMap.get(pid);
            List<ProductColor> pColors = colorsByProduct.getOrDefault(pid, List.of());
            List<ProductImage> pImgs = imagesByProduct.getOrDefault(pid, List.of());

            String fallback = pImgs.stream()
                    .filter(i -> i.getProductColor() == null)
                    .map(ProductImage::getImageUrl)
                    .findFirst()
                    .orElse(StringUtils.hasText(p.getImageUrl()) ? p.getImageUrl() : PLACEHOLDER);

            Map<Long, String> primaryByColorId = new HashMap<>();
            Map<Long, String> backByColorId = new HashMap<>();
            for (ProductImage img : pImgs) {
                if (img.getProductColor() != null) {
                    Long cid = img.getProductColor().getId();
                    if (!primaryByColorId.containsKey(cid)) {
                        primaryByColorId.put(cid, img.getImageUrl());
                    } else if (!backByColorId.containsKey(cid) && !Objects.equals(primaryByColorId.get(cid), img.getImageUrl())) {
                        backByColorId.put(cid, img.getImageUrl());
                    }
                }
            }

            List<ColorSwatchView> swatches = new ArrayList<>();
            for (ProductColor c : pColors) {
                String ownUrl = primaryByColorId.get(c.getId());
                String backUrl = backByColorId.get(c.getId());
                swatches.add(new ColorSwatchView(
                        c.getId(), c.getColorCode(), c.getDisplayName(), c.getHexCode(),
                        ownUrl != null ? ownUrl : fallback, backUrl, ownUrl != null));
            }
            result.put(pid, swatches);
        }
        return result;
    }

    /**
     * Tìm đúng ảnh đại diện cho một ProductVariant (dùng cho Giỏ hàng & Checkout).
     * Khớp chặt chẽ theo (product_id, product_color_id) — không bao giờ nhầm giữa 2 sản phẩm có cùng tên màu.
     */
    @Transactional(readOnly = true)
    public Map<Long, String> resolveVariantImages(Collection<ProductVariant> variants) {
        if (variants == null || variants.isEmpty()) {
            return Map.of();
        }
        List<Long> productIds = variants.stream().map(v -> v.getProduct().getId()).distinct().toList();
        List<ProductImage> allImages = imageRepository
                .findByProductIdInAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(productIds);

        // Key: "productId:colorId" -> primary image URL
        Map<String, String> byProductAndColorId = new HashMap<>();
        // Key: "productId:colorCode" -> primary image URL (dự phòng nếu variant chưa gán FK)
        Map<String, String> byProductAndColorCode = new HashMap<>();
        Map<Long, String> generalByProduct = new HashMap<>();

        for (ProductImage img : allImages) {
            Long pid = img.getProduct().getId();
            if (img.getProductColor() != null) {
                byProductAndColorId.putIfAbsent(pid + ":" + img.getProductColor().getId(), img.getImageUrl());
                byProductAndColorCode.putIfAbsent(pid + ":" + img.getProductColor().getColorCode(), img.getImageUrl());
            } else {
                generalByProduct.putIfAbsent(pid, img.getImageUrl());
            }
        }

        Map<Long, String> resolved = new HashMap<>();
        for (ProductVariant v : variants) {
            Long pid = v.getProduct().getId();
            String url = null;
            if (v.getProductColor() != null) {
                url = byProductAndColorId.get(pid + ":" + v.getProductColor().getId());
            }
            if (url == null && StringUtils.hasText(v.getColor())) {
                url = byProductAndColorCode.get(pid + ":" + normalizeCode(v.getColor()));
            }
            if (url == null) {
                url = generalByProduct.getOrDefault(pid,
                        StringUtils.hasText(v.getProduct().getImageUrl()) ? v.getProduct().getImageUrl() : PLACEHOLDER);
            }
            resolved.put(v.getId(), url);
        }
        return resolved;
    }

    /** Upload nhiều ảnh lên Cloudinary cho đúng (productId, colorId). */
    @Transactional
    public List<ProductImage> uploadColorImages(Long productId, Long colorId, MultipartFile[] files) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        ProductColor color = colorRepository.findByIdAndProductId(colorId, productId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Màu sắc không thuộc sản phẩm này"));
        if (files == null || files.length == 0 || Arrays.stream(files).allMatch(f -> f == null || f.isEmpty())) {
            throw new BusinessException("Vui lòng chọn ít nhất một hình ảnh");
        }
        List<ProductImage> existing = imageRepository
                .findByProductIdAndProductColorIdAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(productId, colorId);
        int nextOrder = existing.stream().mapToInt(ProductImage::getSortOrder).max().orElse(-1) + 1;
        boolean hasPrimary = existing.stream().anyMatch(ProductImage::isPrimaryImage);

        List<ProductImage> saved = new ArrayList<>();
        String folder = "products/" + product.getSlug() + "/" + color.getColorCode();
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) continue;
            UploadedImage uploaded = imageService.upload(file, folder);
            ProductImage pi = new ProductImage();
            pi.setProduct(product);
            pi.setProductColor(color);
            pi.setColor(color.getDisplayName());
            pi.setImageUrl(uploaded.url());
            pi.setPublicId(uploaded.publicId());
            pi.setSortOrder(nextOrder++);
            pi.setActive(true);
            if (!hasPrimary) {
                pi.setPrimaryImage(true);
                hasPrimary = true;
            }
            saved.add(imageRepository.save(pi));
        }
        return saved;
    }

    /** Thêm nhanh ảnh màu bằng URL hợp lệ (hữu ích khi kiểm thử / chưa cấu hình Cloudinary). */
    @Transactional
    public ProductImage addColorImageByUrl(Long productId, Long colorId, String rawUrl) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        ProductColor color = colorRepository.findByIdAndProductId(colorId, productId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Màu sắc không thuộc sản phẩm này"));
        String url = rawUrl == null ? "" : rawUrl.trim();
        if (!url.startsWith("https://") && !url.startsWith("http://") && !url.startsWith("/")) {
            throw new BusinessException("URL hình ảnh phải bắt đầu bằng http://, https:// hoặc /");
        }
        List<ProductImage> existing = imageRepository
                .findByProductIdAndProductColorIdAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(productId, colorId);
        int nextOrder = existing.stream().mapToInt(ProductImage::getSortOrder).max().orElse(-1) + 1;
        boolean hasPrimary = existing.stream().anyMatch(ProductImage::isPrimaryImage);

        ProductImage pi = new ProductImage();
        pi.setProduct(product);
        pi.setProductColor(color);
        pi.setColor(color.getDisplayName());
        pi.setImageUrl(url);
        pi.setSortOrder(nextOrder);
        pi.setActive(true);
        pi.setPrimaryImage(!hasPrimary);
        return imageRepository.save(pi);
    }

    /** Chọn ảnh đại diện cho đúng màu đó (không ảnh hưởng ảnh đại diện của màu khác). */
    @Transactional
    public void setColorPrimaryImage(Long productId, Long colorId, Long imageId) {
        ProductImage target = imageRepository.findById(imageId)
                .filter(i -> i.getProduct().getId().equals(productId)
                        && i.getProductColor() != null
                        && i.getProductColor().getId().equals(colorId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy ảnh thuộc màu này"));
        imageRepository.clearPrimaryForColor(productId, colorId);
        ProductImage managed = imageRepository.findById(target.getId()).orElseThrow();
        managed.setPrimaryImage(true);
        imageRepository.save(managed);
    }

    /** Cập nhật thứ tự hiển thị (display_order) của ảnh. */
    @Transactional
    public void updateImageSortOrder(Long productId, Long imageId, int sortOrder) {
        if (sortOrder < 0) {
            throw new BusinessException("Thứ tự hiển thị không được âm");
        }
        ProductImage img = imageRepository.findById(imageId)
                .filter(i -> i.getProduct().getId().equals(productId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy ảnh"));
        img.setSortOrder(sortOrder);
    }

    /** Xóa ảnh của một màu (tự động chọn ảnh kế tiếp cùng màu làm ảnh chính nếu xóa ảnh chính; xóa Cloudinary afterCommit). */
    @Transactional
    public void deleteColorImage(Long productId, Long colorId, Long imageId) {
        ProductImage img = imageRepository.findById(imageId)
                .filter(i -> i.getProduct().getId().equals(productId)
                        && i.getProductColor() != null
                        && i.getProductColor().getId().equals(colorId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy ảnh thuộc màu này"));
        String publicId = img.getPublicId();
        boolean wasPrimary = img.isPrimaryImage();
        imageRepository.delete(img);
        imageRepository.flush();

        if (wasPrimary) {
            imageRepository.findByProductIdAndProductColorIdAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(productId, colorId)
                    .stream().findFirst().ifPresent(next -> {
                        next.setPrimaryImage(true);
                        imageRepository.save(next);
                    });
        }
        if (StringUtils.hasText(publicId)) {
            imageService.delete(publicId);
        }
    }

    /** Cập nhật mã HEX tùy chọn của một màu. */
    @Transactional
    public void updateColorHex(Long productId, Long colorId, String hexCode) {
        ProductColor color = colorRepository.findByIdAndProductId(colorId, productId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy màu sắc"));
        if (!StringUtils.hasText(hexCode)) {
            color.setHexCode(null);
            return;
        }
        String cleaned = hexCode.trim();
        if (!cleaned.matches("^#[0-9A-Fa-f]{6}$")) {
            throw new BusinessException("Mã màu HEX phải có định dạng #RRGGBB (ví dụ: #1C1C1C)");
        }
        color.setHexCode(cleaned.toUpperCase(Locale.ROOT));
    }

    /** Thống kê tỷ lệ màu đã có ảnh riêng cho danh sách quản trị sản phẩm. */
    @Transactional(readOnly = true)
    public Map<Long, ColorCoverage> coverageForProducts(Collection<Product> products) {
        Map<Long, List<ColorSwatchView>> swatches = swatchesForProducts(products);
        Map<Long, ColorCoverage> map = new HashMap<>();
        swatches.forEach((pid, list) -> {
            long total = list.size();
            long withImages = list.stream().filter(ColorSwatchView::hasColorImages).count();
            map.put(pid, new ColorCoverage(withImages, total));
        });
        return map;
    }

    /** Báo cáo kiểm toán toàn bộ sản phẩm & màu sắc cho công cụ quản trị ảnh màu. */
    @Transactional
    public List<ProductAuditRow> auditAllProducts(boolean onlyMissing) {
        List<Product> products = productRepository.findAll(org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Direction.ASC, "id"));
        List<ProductAuditRow> rows = new ArrayList<>();
        for (Product p : products) {
            Product full = productRepository.findWithVariantsById(p.getId()).orElse(p);
            ProductMedia media = buildProductMedia(full);
            if (!onlyMissing || media.colorsMissingImagesCount() > 0) {
                rows.add(new ProductAuditRow(full, media));
            }
        }
        return rows;
    }

    public static String cleanDisplayName(String raw) {
        if (raw == null) return "";
        String nfc = Normalizer.normalize(raw, Normalizer.Form.NFC);
        return nfc.trim().replaceAll("\\s+", " ");
    }

    public static String normalizeCode(String displayName) {
        String cleaned = cleanDisplayName(displayName);
        if (cleaned.isEmpty()) return "";
        String slug = SlugUtil.slugify(cleaned);
        return slug.isEmpty() ? cleaned.toLowerCase(Locale.ROOT) : slug;
    }

    private static ImageItem toItem(ProductImage i) {
        return new ImageItem(i.getId(), i.getImageUrl(), i.getSortOrder(), i.isPrimaryImage());
    }

    public record ColorCoverage(long withImages, long totalColors) {
        public static final ColorCoverage EMPTY = new ColorCoverage(0, 0);
    }

    public record ProductAuditRow(Product product, ProductMedia media) {}
}
