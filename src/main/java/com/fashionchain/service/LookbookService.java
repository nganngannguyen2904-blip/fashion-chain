package com.fashionchain.service;

import com.fashionchain.dto.LookbookForm;
import com.fashionchain.dto.ProductDetailView;
import com.fashionchain.dto.UploadedImage;
import com.fashionchain.entity.Lookbook;
import com.fashionchain.entity.LookbookItem;
import com.fashionchain.entity.Product;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.LookbookRepository;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.util.SlugUtil;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@Service
public class LookbookService {

    private final LookbookRepository lookbookRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;
    private final ImageService imageService;

    public LookbookService(LookbookRepository lookbookRepository,
                           ProductRepository productRepository,
                           ProductService productService,
                           ImageService imageService) {
        this.lookbookRepository = lookbookRepository;
        this.productRepository = productRepository;
        this.productService = productService;
        this.imageService = imageService;
    }

    @Transactional(readOnly = true)
    public List<Lookbook> findAllAdmin() {
        return lookbookRepository.findAllByOrderByDisplayOrderAscIdDesc();
    }

    @Transactional(readOnly = true)
    public List<Lookbook> listActive() {
        return lookbookRepository.findByActiveTrueOrderByDisplayOrderAscIdDesc().stream()
                .filter(Lookbook::isLiveNow)
                .toList();
    }

    @Transactional(readOnly = true)
    public Lookbook getById(Long id) {
        return lookbookRepository.findWithItemsById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy Lookbook"));
    }

    @Transactional(readOnly = true)
    public Lookbook getActiveBySlug(String slug) {
        Lookbook lookbook = lookbookRepository.findBySlugAndActiveTrue(slug)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy bộ sưu tập Lookbook"));
        if (!lookbook.isLiveNow()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "Bộ sưu tập này hiện chưa mở hiển thị");
        }
        return lookbook;
    }

    @Transactional(readOnly = true)
    public List<ShopTheLookEntry> buildShopTheLook(Lookbook lookbook) {
        List<ShopTheLookEntry> entries = new ArrayList<>();
        for (LookbookItem item : lookbook.getItems()) {
            Product p = item.getProduct();
            if (p == null || !p.isActive()) continue;
            ProductDetailView detail = productService.detail(p.getSlug());
            entries.add(new ShopTheLookEntry(
                    item.getId(),
                    item.getStylingNote(),
                    item.getHotspotX(),
                    item.getHotspotY(),
                    detail
            ));
        }
        return entries;
    }

    @Transactional
    public Lookbook create(LookbookForm form, MultipartFile coverFile) {
        validateDates(form);
        Lookbook l = new Lookbook();
        l.setSlug(uniqueSlug(form.getTitle(), null));
        applyForm(l, form);
        handleCoverUpload(l, coverFile);
        syncItems(l, form.getProductIds());
        return lookbookRepository.save(l);
    }

    @Transactional
    public Lookbook update(Long id, LookbookForm form, MultipartFile coverFile) {
        validateDates(form);
        Lookbook l = getById(id);
        if (!l.getTitle().equalsIgnoreCase(form.getTitle().trim())) {
            l.setSlug(uniqueSlug(form.getTitle(), id));
        }
        applyForm(l, form);
        handleCoverUpload(l, coverFile);
        syncItems(l, form.getProductIds());
        return lookbookRepository.save(l);
    }

    @Transactional
    public void toggleActive(Long id) {
        Lookbook l = getById(id);
        l.setActive(!l.isActive());
        lookbookRepository.save(l);
    }

    @Transactional
    public void delete(Long id) {
        Lookbook l = getById(id);
        String oldCover = l.getCoverImagePublicId();
        lookbookRepository.delete(l);
        imageService.delete(oldCover);
    }

    private void validateDates(LookbookForm form) {
        if (form.getStartDate() != null && form.getEndDate() != null && form.getEndDate().isBefore(form.getStartDate())) {
            throw new BusinessException("Ngày kết thúc phải sau ngày bắt đầu");
        }
    }

    private void applyForm(Lookbook l, LookbookForm f) {
        l.setTitle(f.getTitle().trim());
        l.setSeason(trimToNull(f.getSeason()));
        l.setSubtitle(trimToNull(f.getSubtitle()));
        l.setDescription(trimToNull(f.getDescription()));
        if (StringUtils.hasText(f.getCoverImageUrl())) {
            l.setCoverImageUrl(f.getCoverImageUrl().trim());
        }
        l.setGalleryImages(trimToNull(f.getGalleryImages()));
        l.setStartDate(f.getStartDate());
        l.setEndDate(f.getEndDate());
        l.setActive(f.isActive());
        l.setDisplayOrder(f.getDisplayOrder());
    }

    private void handleCoverUpload(Lookbook l, MultipartFile coverFile) {
        if (coverFile != null && !coverFile.isEmpty()) {
            UploadedImage uploaded = imageService.upload(coverFile, "lookbooks");
            String oldId = l.getCoverImagePublicId();
            l.setCoverImageUrl(uploaded.url());
            l.setCoverImagePublicId(uploaded.publicId());
            imageService.delete(oldId);
        }
    }

    private void syncItems(Lookbook lookbook, List<Long> productIds) {
        lookbook.getItems().clear();
        if (productIds == null || productIds.isEmpty()) return;
        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>(productIds);
        Map<Long, Product> productMap = new HashMap<>();
        productRepository.findAllById(uniqueIds).forEach(p -> productMap.put(p.getId(), p));
        int[][] defaultHotspots = {{48, 34}, {52, 52}, {46, 74}, {66, 44}, {34, 62}, {58, 28}};
        int idx = 0;
        for (Long pid : uniqueIds) {
            Product p = productMap.get(pid);
            if (p == null) continue;
            LookbookItem item = new LookbookItem();
            item.setLookbook(lookbook);
            item.setProduct(p);
            item.setSortOrder(idx + 1);
            int[] hs = defaultHotspots[idx % defaultHotspots.length];
            item.setHotspotX(hs[0]);
            item.setHotspotY(hs[1]);
            lookbook.getItems().add(item);
            idx++;
        }
    }

    private String uniqueSlug(String title, Long ignoreId) {
        String base = SlugUtil.slugify(title);
        if (base.isBlank()) base = "lookbook";
        String candidate = base;
        int n = 2;
        while (ignoreId == null ? lookbookRepository.existsBySlug(candidate) : lookbookRepository.existsBySlugAndIdNot(candidate, ignoreId)) {
            candidate = base + "-" + n++;
        }
        return candidate;
    }

    private static String trimToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }

    public record ShopTheLookEntry(
            Long itemId,
            String stylingNote,
            int hotspotX,
            int hotspotY,
            ProductDetailView detail
    ) {}
}
