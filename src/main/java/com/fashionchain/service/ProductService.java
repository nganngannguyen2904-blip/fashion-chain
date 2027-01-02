package com.fashionchain.service;

import com.fashionchain.dto.ColorSwatchView;
import com.fashionchain.dto.ProductCardStats;
import com.fashionchain.dto.ProductDetailView;
import com.fashionchain.dto.ProductDetailView.VariantStock;
import com.fashionchain.dto.ProductFilter;
import com.fashionchain.dto.ProductForm;
import com.fashionchain.dto.UploadedImage;
import com.fashionchain.entity.BranchInventory;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.ProductColor;
import com.fashionchain.entity.ProductImage;
import com.fashionchain.entity.ProductVariant;
import com.fashionchain.entity.StoreBranch;
import com.fashionchain.entity.enums.ProductGender;
import com.fashionchain.entity.enums.SizeGuideType;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.*;
import com.fashionchain.util.SlugUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final StoreBranchRepository branchRepository;
    private final BranchInventoryRepository inventoryRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository productImageRepository;
    private final ReviewRepository reviewRepository;
    private final ImageService imageService;
    private final ProductColorService productColorService;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository,
                          StoreBranchRepository branchRepository, BranchInventoryRepository inventoryRepository,
                          ProductVariantRepository variantRepository, ProductImageRepository productImageRepository,
                          ReviewRepository reviewRepository, ImageService imageService,
                          ProductColorService productColorService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.branchRepository = branchRepository;
        this.inventoryRepository = inventoryRepository;
        this.variantRepository = variantRepository;
        this.productImageRepository = productImageRepository;
        this.reviewRepository = reviewRepository;
        this.imageService = imageService;
        this.productColorService = productColorService;
    }

    @Transactional(readOnly = true)
    public Page<Product> shopSearch(String keyword, Long categoryId, Pageable pageable) {
        return productRepository.search(blankToNull(keyword), categoryId, pageable);
    }

    @Transactional(readOnly = true)
    public List<Product> featuredProducts() {
        return productRepository.findTop8ByActiveTrueAndFeaturedTrueOrderByIdDesc();
    }

    @Transactional(readOnly = true)
    public List<Product> relatedProducts(Product product) {
        return productRepository.findTop8ByActiveTrueAndCategoryIdAndIdNotOrderByIdDesc(
                product.getCategory().getId(), product.getId());
    }

    /**
     * Gợi ý phối đồ (Mix & Match): đang xem Áo -> gợi ý Quần; đang xem Quần -> gợi ý Áo; khác -> gợi ý Phụ kiện/Áo khoác.
     */
    @Transactional(readOnly = true)
    public List<Product> mixMatchProducts(Product product) {
        SizeGuideType targetType = switch (product.getSizeGuideType()) {
            case TOP, OUTERWEAR -> SizeGuideType.BOTTOM;
            case BOTTOM -> SizeGuideType.TOP;
            case DRESS -> SizeGuideType.OUTERWEAR;
            case ACCESSORY -> SizeGuideType.TOP;
        };
        var candidates = productRepository.filter(
                null, null, null, null, null, null, null, null, true, null, product.getGender(), "sold",
                PageRequest.of(0, 24)).getContent();
        return candidates.stream()
                .filter(p -> !p.getId().equals(product.getId()) && p.getSizeGuideType() == targetType)
                .limit(4)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Product> suggest(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return List.of();
        }
        return productRepository.suggest(keyword.trim(), PageRequest.of(0, 6));
    }

    @Transactional(readOnly = true)
    public Page<Product> filter(ProductFilter f, Pageable pageable) {
        return productRepository.filter(blankToNull(f.q()), f.category(), f.branch(), f.minPrice(), f.maxPrice(),
                blankToNull(f.size()), blankToNull(f.color()), f.onSale(), f.inStockOnly(), f.style(), f.gender(), f.sortKey(), pageable);
    }

    @Transactional(readOnly = true)
    public List<String> filterColors() {
        return variantRepository.activeColors();
    }

    private static final List<String> ALLOWED_SIZES = List.of("S", "M", "L", "XL");

    @Transactional(readOnly = true)
    public List<String> filterSizes() {
        return variantRepository.activeSizes().stream()
                .filter(ALLOWED_SIZES::contains)
                .sorted(Comparator.comparingInt(ALLOWED_SIZES::indexOf))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductCardStats cardStats(Collection<Product> products) {
        List<Long> ids = products.stream().map(Product::getId).toList();
        if (ids.isEmpty()) {
            return new ProductCardStats(Map.of(), Map.of());
        }
        Map<Long, Long> sold = toMap(productRepository.soldByProduct(ids));
        Map<Long, Long> branches = toMap(productRepository.branchesInStock(ids));
        Map<Long, Double> ratingAvg = new HashMap<>();
        Map<Long, Long> ratingCount = new HashMap<>();
        for (Object[] r : reviewRepository.ratingStatsByProducts(ids)) {
            Long pid = (Long) r[0];
            ratingAvg.put(pid, Math.round(((Number) r[1]).doubleValue() * 10.0) / 10.0);
            ratingCount.put(pid, ((Number) r[2]).longValue());
        }
        Map<Long, String> hoverImg = new HashMap<>();
        Map<Long, List<ProductImage>> byProduct = productImageRepository
                .findByProductIdInAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(ids).stream()
                .collect(Collectors.groupingBy(pi -> pi.getProduct().getId()));
        for (Product p : products) {
            List<ProductImage> imgs = byProduct.getOrDefault(p.getId(), List.of());
            // Ưu tiên ảnh thứ 2 (mặt sau) của cùng màu với ảnh chính; nếu không có thì lấy ảnh thứ 2 bất kỳ khác ảnh chính
            Long mainColorId = imgs.stream()
                    .filter(i -> Objects.equals(i.getImageUrl(), p.getImageUrl()) && i.getProductColor() != null)
                    .map(i -> i.getProductColor().getId())
                    .findFirst()
                    .orElse(null);

            Optional<ProductImage> backImg = Optional.empty();
            if (mainColorId != null) {
                backImg = imgs.stream()
                        .filter(i -> i.getProductColor() != null
                                && mainColorId.equals(i.getProductColor().getId())
                                && !Objects.equals(i.getImageUrl(), p.getImageUrl()))
                        .findFirst();
            }
            if (backImg.isEmpty()) {
                backImg = imgs.stream()
                        .filter(i -> !Objects.equals(i.getImageUrl(), p.getImageUrl()))
                        .findFirst();
            }
            backImg.ifPresent(i -> hoverImg.put(p.getId(), i.getImageUrl()));
        }
        Map<Long, List<String>> colors = new HashMap<>();
        variantRepository.findByProductIdIn(ids).forEach(v ->
                colors.computeIfAbsent(v.getProduct().getId(), k -> new ArrayList<>())
                        .add(v.getColor()));
        colors.replaceAll((k, v) -> v.stream().distinct().limit(8).toList());

        Map<Long, List<ColorSwatchView>> swatches = productColorService.swatchesForProducts(products);
        return new ProductCardStats(sold, branches, ratingAvg, ratingCount, hoverImg, colors, swatches);
    }

    private static Map<Long, Long> toMap(List<Object[]> rows) {
        Map<Long, Long> m = new HashMap<>();
        rows.forEach(r -> m.put((Long) r[0], ((Number) r[1]).longValue()));
        return m;
    }

    @Transactional(readOnly = true)
    public Page<Product> adminSearch(String keyword, Pageable pageable) {
        return adminSearch(keyword, null, null, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Product> adminSearch(String keyword, Long categoryId, Boolean active, Pageable pageable) {
        return productRepository.adminSearch(blankToNull(keyword), categoryId, active, pageable);
    }

    @Transactional(readOnly = true)
    public Product getForEdit(Long id) {
        return productRepository.findWithVariantsById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
    }

    @Transactional(readOnly = true)
    public List<ProductImage> listImages(Long productId) {
        return productImageRepository.findByProductIdAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(productId);
    }

    @Transactional(readOnly = true)
    public List<ProductImage> listGeneralImages(Long productId) {
        return productImageRepository.findByProductIdAndProductColorIsNullAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(productId);
    }

    @Transactional
    public ProductDetailView detail(String slug) {
        Product product = productRepository.findWithVariantsBySlugAndActiveTrue(slug)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        // Đảm bảo mọi biến thể của sản phẩm đều có liên kết ProductColor chuẩn hóa
        List<ProductColor> syncedColors = productColorService.syncColorsForProduct(product);
        Map<String, ProductColor> colorByCode = syncedColors.stream()
                .collect(Collectors.toMap(ProductColor::getColorCode, c -> c, (a, b) -> a));

        List<StoreBranch> branches = branchRepository.findByActiveTrueOrderByIdAsc();
        Set<Long> activeIds = branches.stream().map(StoreBranch::getId).collect(Collectors.toSet());

        Map<Long, Map<Long, Integer>> stock = new HashMap<>();
        for (BranchInventory row : inventoryRepository.findByVariantProductId(product.getId())) {
            Long branchId = row.getBranch().getId();
            if (activeIds.contains(branchId)) {
                stock.computeIfAbsent(row.getVariant().getId(), k -> new TreeMap<>()).put(branchId, row.getQuantity());
            }
        }
        List<VariantStock> variants = product.getVariants().stream().map(v -> {
            Map<Long, Integer> byBranch = stock.getOrDefault(v.getId(), Map.of());
            String cCode = ProductColorService.normalizeCode(v.getColor());
            ProductColor pc = v.getProductColor() != null ? v.getProductColor() : colorByCode.get(cCode);
            return new VariantStock(v.getId(), pc != null ? pc.getId() : null, cCode, v.getColor(), v.getSize(), byBranch,
                    byBranch.values().stream().mapToInt(Integer::intValue).sum());
        }).toList();
        List<String> colors = syncedColors.stream().map(ProductColor::getDisplayName).toList();
        List<String> sizes = product.getVariants().stream()
                .map(ProductVariant::getSize)
                .distinct()
                .sorted(Comparator.comparingInt((String s) -> ALLOWED_SIZES.contains(s) ? ALLOWED_SIZES.indexOf(s) : 100).thenComparing(s -> s))
                .toList();
        var colorMedia = productColorService.buildProductMedia(product);
        return new ProductDetailView(product, variants, colors, sizes, branches, colorMedia);
    }

    @Transactional
    public Product create(ProductForm form, MultipartFile image) {
        return create(form, image, null);
    }

    @Transactional
    public Product create(ProductForm form, MultipartFile image, MultipartFile backImage) {
        List<String> colors = parseList(form.getColors(), 30, false);
        List<String> sizes = parseAllowedSizes(form.getSizes());
        if (colors.isEmpty() || sizes.isEmpty()) {
            throw new BusinessException("Cần ít nhất một màu và một size");
        }
        UploadedImage uploaded = hasFile(image) ? imageService.upload(image, "products") : null;
        UploadedImage uploadedBack = hasFile(backImage) ? imageService.upload(backImage, "products") : null;

        Product product = new Product();
        apply(product, form);
        product.setSlug(SlugUtil.unique(form.getName(), productRepository::existsBySlug));
        if (uploaded != null) {
            product.setImageUrl(uploaded.url());
            product.setImagePublicId(uploaded.publicId());
        }
        productRepository.save(product);
        if (uploaded != null) {
            ProductImage pi = new ProductImage();
            pi.setProduct(product);
            pi.setImageUrl(uploaded.url());
            pi.setPublicId(uploaded.publicId());
            pi.setPrimaryImage(true);
            pi.setSortOrder(0);
            pi.setActive(true);
            productImageRepository.save(pi);
        }
        if (uploadedBack != null) {
            ProductImage backPi = new ProductImage();
            backPi.setProduct(product);
            backPi.setImageUrl(uploadedBack.url());
            backPi.setPublicId(uploadedBack.publicId());
            backPi.setPrimaryImage(false);
            backPi.setSortOrder(1);
            backPi.setActive(true);
            productImageRepository.save(backPi);
        }
        addVariants(product, colors, sizes);
        productColorService.syncColorsForProduct(product);
        return product;
    }

    @Transactional
    public void update(Long id, ProductForm form, MultipartFile image) {
        update(id, form, image, null);
    }

    @Transactional
    public void update(Long id, ProductForm form, MultipartFile image, MultipartFile backImage) {
        Product product = getForEdit(id);
        String oldPublicId = null;
        if (hasFile(image)) {
            UploadedImage uploaded = imageService.upload(image, "products");
            oldPublicId = product.getImagePublicId();
            product.setImageUrl(uploaded.url());
            product.setImagePublicId(uploaded.publicId());
            ProductImage pi = new ProductImage();
            pi.setProduct(product);
            pi.setImageUrl(uploaded.url());
            pi.setPublicId(uploaded.publicId());
            pi.setPrimaryImage(true);
            pi.setSortOrder(0);
            pi.setActive(true);
            productImageRepository.save(pi);
        }
        if (hasFile(backImage)) {
            UploadedImage uploadedBack = imageService.upload(backImage, "products");
            ProductImage backPi = new ProductImage();
            backPi.setProduct(product);
            backPi.setImageUrl(uploadedBack.url());
            backPi.setPublicId(uploadedBack.publicId());
            backPi.setPrimaryImage(false);
            backPi.setSortOrder(1);
            backPi.setActive(true);
            productImageRepository.save(backPi);
        }
        apply(product, form);
        List<String> newColors = parseList(form.getColors(), 30, false);
        List<String> newSizes = parseAllowedSizes(form.getSizes());
        if (!newColors.isEmpty() && newSizes.isEmpty()) {
            newSizes = product.getVariants().stream().map(ProductVariant::getSize).distinct().toList();
        } else if (newColors.isEmpty() && !newSizes.isEmpty()) {
            newColors = product.getVariants().stream().map(ProductVariant::getColor).distinct().toList();
        }
        addVariants(product, newColors, newSizes);
        productColorService.syncColorsForProduct(product);
        if (oldPublicId != null) {
            imageService.delete(oldPublicId);
        }
    }

    @Transactional
    public void addGalleryImages(Long productId, MultipartFile[] files, String color) {
        Product product = getForEdit(productId);
        if (files == null || files.length == 0) {
            throw new BusinessException("Vui lòng chọn ít nhất một ảnh");
        }
        List<ProductColor> synced = productColorService.syncColorsForProduct(product);
        ProductColor matchedColor = null;
        if (StringUtils.hasText(color)) {
            String targetCode = ProductColorService.normalizeCode(color);
            matchedColor = synced.stream().filter(c -> c.getColorCode().equals(targetCode)).findFirst().orElse(null);
        }
        if (matchedColor != null) {
            productColorService.uploadColorImages(productId, matchedColor.getId(), files);
            return;
        }
        int order = productImageRepository
                .findByProductIdAndProductColorIsNullAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(productId).size();
        for (MultipartFile f : files) {
            if (!hasFile(f)) continue;
            UploadedImage uploaded = imageService.upload(f, "products");
            ProductImage pi = new ProductImage();
            pi.setProduct(product);
            pi.setImageUrl(uploaded.url());
            pi.setPublicId(uploaded.publicId());
            pi.setColor(null);
            pi.setSortOrder(order++);
            pi.setActive(true);
            if (product.getImageUrl() == null) {
                pi.setPrimaryImage(true);
                product.setImageUrl(uploaded.url());
                product.setImagePublicId(uploaded.publicId());
            }
            productImageRepository.save(pi);
        }
    }

    @Transactional
    public void setPrimaryImage(Long productId, Long imageId) {
        Product product = getForEdit(productId);
        ProductImage target = productImageRepository.findById(imageId)
                .filter(i -> i.getProduct().getId().equals(productId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy ảnh"));
        if (target.getProductColor() != null) {
            productColorService.setColorPrimaryImage(productId, target.getProductColor().getId(), imageId);
            return;
        }
        productImageRepository.clearPrimaryForGeneral(productId);
        ProductImage managed = productImageRepository.findById(imageId).orElseThrow();
        managed.setPrimaryImage(true);
        productImageRepository.save(managed);
        product.setImageUrl(managed.getImageUrl());
        product.setImagePublicId(managed.getPublicId());
    }

    @Transactional
    public void deleteGalleryImage(Long productId, Long imageId) {
        Product product = getForEdit(productId);
        ProductImage img = productImageRepository.findById(imageId)
                .filter(i -> i.getProduct().getId().equals(productId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy ảnh"));
        if (img.getProductColor() != null) {
            productColorService.deleteColorImage(productId, img.getProductColor().getId(), imageId);
            return;
        }
        String publicId = img.getPublicId();
        boolean wasPrimary = img.isPrimaryImage();
        productImageRepository.delete(img);
        if (wasPrimary) {
            productImageRepository.findByProductIdAndProductColorIsNullAndActiveTrueOrderByPrimaryImageDescSortOrderAscIdAsc(productId)
                    .stream().findFirst()
                    .ifPresentOrElse(next -> {
                        next.setPrimaryImage(true);
                        product.setImageUrl(next.getImageUrl());
                        product.setImagePublicId(next.getPublicId());
                    }, () -> {
                        product.setImageUrl(null);
                        product.setImagePublicId(null);
                    });
        }
        if (publicId != null) {
            imageService.delete(publicId);
        }
    }

    @Transactional
    public void setActive(Long id, boolean active) {
        productRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"))
                .setActive(active);
    }

    private List<String> parseAllowedSizes(String raw) {
        List<String> parsed = parseList(raw, 10, true);
        for (String s : parsed) {
            if (!ALLOWED_SIZES.contains(s)) {
                throw new BusinessException("Chỉ hỗ trợ 4 size chuẩn thống nhất: S, M, L, XL (không dùng size số hoặc cỡ khác)");
            }
        }
        return parsed.stream().sorted(Comparator.comparingInt(ALLOWED_SIZES::indexOf)).toList();
    }

    private void addVariants(Product product, List<String> colors, List<String> sizes) {
        Set<String> existing = product.getVariants().stream()
                .map(v -> key(v.getColor(), v.getSize())).collect(Collectors.toSet());
        List<ProductVariant> added = new ArrayList<>();
        for (String color : colors) {
            for (String size : sizes) {
                if (existing.add(key(color, size))) {
                    ProductVariant v = new ProductVariant();
                    v.setColor(color);
                    v.setSize(size);
                    v.setSku(uniqueSku(product.getId(), color, size));
                    product.addVariant(v);
                    added.add(v);
                }
            }
        }
        if (added.isEmpty()) {
            return;
        }
        variantRepository.saveAll(added);
        List<BranchInventory> rows = new ArrayList<>();
        for (StoreBranch branch : branchRepository.findAll()) {
            for (ProductVariant v : added) {
                BranchInventory row = new BranchInventory();
                row.setBranch(branch);
                row.setVariant(v);
                rows.add(row);
            }
        }
        inventoryRepository.saveAll(rows);
    }

    private String uniqueSku(Long productId, String color, String size) {
        String colorCode = SlugUtil.slugify(color).replace("-", "").toUpperCase(Locale.ROOT);
        String base = String.format("P%02d-%s-%s", productId,
                colorCode.substring(0, Math.min(12, colorCode.length())),
                SlugUtil.slugify(size).toUpperCase(Locale.ROOT));
        String sku = base;
        for (int i = 2; variantRepository.existsBySku(sku); i++) {
            sku = base + "-" + i;
        }
        return sku;
    }

    private void apply(Product product, ProductForm form) {
        product.setName(form.getName().trim());
        product.setCategory(categoryRepository.findById(form.getCategoryId())
                .orElseThrow(() -> new BusinessException("Danh mục không tồn tại")));
        product.setPrice(form.getPrice());
        if (form.getOriginalPrice() != null && form.getOriginalPrice().compareTo(form.getPrice()) > 0) {
            product.setOriginalPrice(form.getOriginalPrice());
        } else {
            product.setOriginalPrice(null);
        }
        product.setMaterial(blankToNull(form.getMaterial()));
        product.setSizeGuideType(form.getSizeGuideType() != null ? form.getSizeGuideType() : SizeGuideType.TOP);
        product.setStyle(form.getStyle());
        product.setGender(form.getGender() != null ? form.getGender() : ProductGender.UNISEX);
        product.setFeatured(form.isFeatured());
        product.setDescription(blankToNull(form.getDescription()));
        product.setActive(form.isActive());
    }

    private static List<String> parseList(String csv, int maxLength, boolean upper) {
        if (!StringUtils.hasText(csv)) {
            return List.of();
        }
        Map<String, String> seen = new LinkedHashMap<>();
        for (String part : csv.split(",")) {
            String s = ProductColorService.cleanDisplayName(part);
            if (s.isEmpty()) continue;
            if (s.length() > maxLength) {
                throw new BusinessException("Giá trị \"" + s + "\" quá dài (tối đa " + maxLength + " ký tự)");
            }
            String value = upper ? s.toUpperCase(Locale.ROOT) : s;
            String dedupeKey = upper ? value : ProductColorService.normalizeCode(value);
            seen.putIfAbsent(dedupeKey, value);
        }
        return List.copyOf(seen.values());
    }

    private static String key(String color, String size) {
        return ProductColorService.normalizeCode(color) + "|" + size.trim().toUpperCase(Locale.ROOT);
    }

    private static boolean hasFile(MultipartFile f) {
        return f != null && !f.isEmpty();
    }

    private static String blankToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
