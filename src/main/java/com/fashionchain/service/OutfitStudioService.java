package com.fashionchain.service;

import com.fashionchain.entity.*;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;

@Service
public class OutfitStudioService {

    private final CustomerOutfitRepository outfitRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final WardrobeItemRepository wardrobeItemRepository;
    private final BranchInventoryRepository inventoryRepository;
    private final CartService cartService;

    public OutfitStudioService(CustomerOutfitRepository outfitRepository,
                               UserRepository userRepository,
                               ProductRepository productRepository,
                               ProductVariantRepository variantRepository,
                               WardrobeItemRepository wardrobeItemRepository,
                               BranchInventoryRepository inventoryRepository,
                               CartService cartService) {
        this.outfitRepository = outfitRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.wardrobeItemRepository = wardrobeItemRepository;
        this.inventoryRepository = inventoryRepository;
        this.cartService = cartService;
    }

    public record OutfitSummary(
            CustomerOutfit outfit,
            BigDecimal totalValue,
            BigDecimal newItemsValue,
            int ownedCount,
            int buyableCount,
            List<String> warnings
    ) {}

    public record AddOutfitToCartResult(int addedCount, List<String> skippedReasons) {}

    @Transactional(readOnly = true)
    public List<OutfitSummary> listForCustomer(Long userId) {
        return outfitRepository.findByUserIdOrderByUpdatedAtDescIdDesc(userId).stream()
                .map(this::summarize)
                .toList();
    }

    @Transactional(readOnly = true)
    public OutfitSummary getForCustomer(Long userId, Long outfitId) {
        CustomerOutfit outfit = outfitRepository.findWithItemsByIdAndUserId(outfitId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy bộ phối đồ"));
        return summarize(outfit);
    }

    @Transactional
    public CustomerOutfit create(Long userId, String name, String description) {
        if (!StringUtils.hasText(name)) {
            throw new BusinessException("Vui lòng nhập tên bộ phối đồ");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
        CustomerOutfit outfit = new CustomerOutfit();
        outfit.setUser(user);
        outfit.setName(name.trim());
        outfit.setDescription(StringUtils.hasText(description) ? description.trim() : null);
        return outfitRepository.save(outfit);
    }

    @Transactional
    public CustomerOutfit rename(Long userId, Long outfitId, String name, String description) {
        if (!StringUtils.hasText(name)) {
            throw new BusinessException("Tên bộ phối đồ không được để trống");
        }
        CustomerOutfit outfit = outfitRepository.findWithItemsByIdAndUserId(outfitId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy bộ phối đồ"));
        outfit.setName(name.trim());
        if (description != null) {
            outfit.setDescription(StringUtils.hasText(description) ? description.trim() : null);
        }
        return outfitRepository.save(outfit);
    }

    @Transactional
    public void delete(Long userId, Long outfitId) {
        CustomerOutfit outfit = outfitRepository.findWithItemsByIdAndUserId(outfitId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy bộ phối đồ"));
        outfitRepository.delete(outfit);
    }

    @Transactional
    public CustomerOutfit addCatalogItem(Long userId, Long outfitId, Long productId, Long variantId, String slotLabel) {
        CustomerOutfit outfit = outfitRepository.findWithItemsByIdAndUserId(outfitId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy bộ phối đồ"));
        Product product = productRepository.findById(productId)
                .filter(Product::isActive)
                .orElseThrow(() -> new BusinessException("Sản phẩm không tồn tại hoặc đã ngừng kinh doanh"));

        ProductVariant variant = null;
        if (variantId != null) {
            variant = variantRepository.findById(variantId)
                    .filter(v -> v.getProduct().getId().equals(product.getId()))
                    .orElseThrow(() -> new BusinessException("Biến thể màu/size không hợp lệ cho sản phẩm này"));
        } else if (!product.getVariants().isEmpty()) {
            variant = product.getVariants().get(0);
        }

        String normalizedSlot = normalizeSlot(slotLabel);
        // Nếu cùng slot đã có sản phẩm mới thì thay thế để khách phối đồ nhanh gọn
        outfit.getItems().removeIf(i -> normalizedSlot.equalsIgnoreCase(i.getSlotLabel()) && !i.isFromWardrobe());

        CustomerOutfitItem item = new CustomerOutfitItem();
        item.setProduct(product);
        item.setVariant(variant);
        item.setSlotLabel(normalizedSlot);
        item.setSortOrder(outfit.getItems().size() + 1);
        outfit.addItem(item);
        return outfitRepository.save(outfit);
    }

    @Transactional
    public CustomerOutfit addWardrobeItem(Long userId, Long outfitId, Long wardrobeItemId, String slotLabel) {
        CustomerOutfit outfit = outfitRepository.findWithItemsByIdAndUserId(outfitId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy bộ phối đồ"));
        WardrobeItem wi = wardrobeItemRepository.findByIdAndUserId(wardrobeItemId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy món đồ trong tủ đồ của bạn"));
        if (wi.isReturned()) {
            throw new BusinessException("Món đồ này đã được hoàn trả nên không thể phối từ tủ đồ");
        }
        if (wi.getProduct() == null) {
            throw new BusinessException("Sản phẩm gốc không còn liên kết để phối");
        }

        CustomerOutfitItem item = new CustomerOutfitItem();
        item.setProduct(wi.getProduct());
        item.setVariant(wi.getVariant());
        item.setWardrobeItem(wi);
        item.setSlotLabel(normalizeSlot(slotLabel));
        item.setSortOrder(outfit.getItems().size() + 1);
        outfit.addItem(item);
        return outfitRepository.save(outfit);
    }

    @Transactional
    public void removeItem(Long userId, Long outfitId, Long itemId) {
        CustomerOutfit outfit = outfitRepository.findWithItemsByIdAndUserId(outfitId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy bộ phối đồ"));
        boolean removed = outfit.getItems().removeIf(i -> i.getId().equals(itemId));
        if (!removed) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy món đồ trong outfit");
        }
        outfitRepository.save(outfit);
    }

    /** Thêm toàn bộ sản phẩm mới hợp lệ của outfit vào giỏ hàng, kiểm tra tồn kho và giá tại backend. */
    @Transactional
    public AddOutfitToCartResult addOutfitToCart(Long userId, Long outfitId, Long branchId) {
        CustomerOutfit outfit = outfitRepository.findWithItemsByIdAndUserId(outfitId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy bộ phối đồ"));
        if (outfit.getItems().isEmpty()) {
            throw new BusinessException("Bộ phối đồ chưa có sản phẩm nào");
        }

        int added = 0;
        List<String> skipped = new ArrayList<>();
        for (CustomerOutfitItem item : outfit.getItems()) {
            if (item.isFromWardrobe()) {
                continue; // Món đã sở hữu không cần mua lại
            }
            Product p = item.getProduct();
            if (p == null || !p.isActive()) {
                skipped.add((p != null ? p.getName() : "Sản phẩm") + ": đã ngừng kinh doanh");
                continue;
            }
            ProductVariant v = item.getVariant();
            if (v == null) {
                skipped.add(p.getName() + ": chưa chọn màu và size");
                continue;
            }
            Long targetBranch = resolveAvailableBranch(v.getId(), branchId);
            if (targetBranch == null) {
                skipped.add(p.getName() + " (" + v.getColor() + "/" + v.getSize() + "): tạm hết hàng");
                continue;
            }
            try {
                cartService.addItem(userId, v.getId(), 1, targetBranch);
                added++;
            } catch (BusinessException ex) {
                skipped.add(p.getName() + ": " + ex.getMessage());
            }
        }
        if (added == 0) {
            throw new BusinessException(skipped.isEmpty()
                    ? "Tất cả món trong bộ phối đều là đồ bạn đã sở hữu trong tủ đồ"
                    : "Không thể thêm vào giỏ: " + String.join("; ", skipped));
        }
        return new AddOutfitToCartResult(added, skipped);
    }

    private Long resolveAvailableBranch(Long variantId, Long preferredBranchId) {
        if (preferredBranchId != null) {
            int qty = inventoryRepository.findByVariantIdAndBranchId(variantId, preferredBranchId)
                    .map(BranchInventory::getQuantity).orElse(0);
            if (qty > 0) return preferredBranchId;
        }
        return inventoryRepository.findByVariantIdIn(List.of(variantId)).stream()
                .filter(bi -> bi.getBranch().isActive() && bi.getQuantity() > 0)
                .max(Comparator.comparingInt(BranchInventory::getQuantity))
                .map(bi -> bi.getBranch().getId())
                .orElse(null);
    }

    private OutfitSummary summarize(CustomerOutfit outfit) {
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal newVal = BigDecimal.ZERO;
        int owned = 0;
        int buyable = 0;
        List<String> warnings = new ArrayList<>();

        for (CustomerOutfitItem item : outfit.getItems()) {
            Product p = item.getProduct();
            if (p == null) continue;
            BigDecimal price = p.getPrice() != null ? p.getPrice() : BigDecimal.ZERO;
            total = total.add(price);
            if (item.isFromWardrobe()) {
                owned++;
                if (item.getWardrobeItem().isReturned()) {
                    warnings.add(p.getName() + " (tủ đồ) đã hoàn trả");
                }
            } else {
                buyable++;
                newVal = newVal.add(price);
                if (!p.isActive()) {
                    warnings.add(p.getName() + " đã ngừng kinh doanh");
                } else if (item.getVariant() != null) {
                    int totalStock = inventoryRepository.findByVariantIdIn(List.of(item.getVariant().getId()))
                            .stream().filter(bi -> bi.getBranch().isActive()).mapToInt(BranchInventory::getQuantity).sum();
                    if (totalStock <= 0) {
                        warnings.add(p.getName() + " (" + item.getVariant().getColor() + "/" + item.getVariant().getSize() + ") tạm hết hàng");
                    }
                }
            }
        }
        return new OutfitSummary(outfit, total, newVal, owned, buyable, warnings);
    }

    private String normalizeSlot(String slotLabel) {
        if (!StringUtils.hasText(slotLabel)) return "ITEM";
        return slotLabel.trim().toUpperCase(Locale.ROOT);
    }
}
