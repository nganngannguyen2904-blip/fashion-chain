package com.fashionchain.service;

import com.fashionchain.entity.BranchInventory;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.ProductVariant;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ProductCompareService {

    public static final int MAX_COMPARE = 4;

    private final ProductRepository productRepository;
    private final BranchInventoryRepository inventoryRepository;

    public ProductCompareService(ProductRepository productRepository,
                                 BranchInventoryRepository inventoryRepository) {
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
    }

    public record ComparedProduct(
            Product product,
            List<String> colors,
            List<String> sizes,
            int totalStock,
            long branchesInStock,
            Long defaultVariantId,
            Long defaultBranchId
    ) {}

    public record CompareView(
            List<ComparedProduct> items,
            boolean sameGroup,
            String groupWarning
    ) {}

    @Transactional(readOnly = true)
    public CompareView compare(List<Long> rawIds) {
        if (rawIds == null || rawIds.isEmpty()) {
            return new CompareView(List.of(), true, null);
        }
        List<Long> uniqueIds = rawIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .limit(MAX_COMPARE)
                .toList();

        List<ComparedProduct> result = new ArrayList<>();
        Set<String> guideTypes = new HashSet<>();

        for (Long id : uniqueIds) {
            Optional<Product> opt = productRepository.findById(id).filter(Product::isActive);
            if (opt.isEmpty()) continue;
            Product p = opt.get();
            // Khởi tạo category và variants trong transaction
            if (p.getCategory() != null) p.getCategory().getName();
            guideTypes.add(p.getSizeGuideType().name());

            List<ProductVariant> variants = p.getVariants();
            List<String> colors = variants.stream().map(ProductVariant::getColor).distinct().toList();
            List<String> sizes = variants.stream().map(ProductVariant::getSize).distinct().toList();
            List<Long> vIds = variants.stream().map(ProductVariant::getId).toList();

            List<BranchInventory> invs = vIds.isEmpty()
                    ? List.of()
                    : inventoryRepository.findByVariantIdIn(vIds).stream()
                            .filter(bi -> bi.getBranch().isActive()).toList();

            int totalStock = invs.stream().mapToInt(BranchInventory::getQuantity).sum();
            long branchesInStock = invs.stream()
                    .filter(bi -> bi.getQuantity() > 0)
                    .map(bi -> bi.getBranch().getId())
                    .distinct()
                    .count();

            BranchInventory best = invs.stream()
                    .filter(bi -> bi.getQuantity() > 0)
                    .max(Comparator.comparingInt(BranchInventory::getQuantity))
                    .orElse(null);

            result.add(new ComparedProduct(
                    p,
                    colors,
                    sizes,
                    totalStock,
                    branchesInStock,
                    best != null ? best.getVariant().getId() : (variants.isEmpty() ? null : variants.get(0).getId()),
                    best != null ? best.getBranch().getId() : null
            ));
        }

        boolean sameGroup = guideTypes.size() <= 1;
        String warning = sameGroup ? null
                : "Các sản phẩm thuộc nhóm trang phục khác nhau — hệ thống chỉ hiển thị các thuộc tính tương thích để so sánh khách quan.";
        return new CompareView(result, sameGroup, warning);
    }
}
