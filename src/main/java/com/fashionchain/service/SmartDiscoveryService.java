package com.fashionchain.service;

import com.fashionchain.entity.CustomerSearchHistory;
import com.fashionchain.entity.LoyaltyAccount;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.ProductVariant;
import com.fashionchain.entity.User;
import com.fashionchain.entity.Wishlist;
import com.fashionchain.entity.enums.ProductStyle;
import com.fashionchain.repository.CustomerSearchHistoryRepository;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.repository.WishlistRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;

/**
 * Thuật toán Smart Discovery & Recommendation thuần Java:
 * chấm điểm (scoring) theo dịp mặc, phong cách, màu sắc, từ khóa, wishlist và lịch sử tìm kiếm.
 */
@Service
public class SmartDiscoveryService {

    public static final Map<String, String> OCCASIONS = new LinkedHashMap<>();
    public static final Map<String, String> DISCOVERY_STYLES = new LinkedHashMap<>();

    static {
        OCCASIONS.put("EVERYDAY", "Hằng ngày (Everyday)");
        OCCASIONS.put("OFFICE", "Công sở (Office)");
        OCCASIONS.put("WEEKEND", "Cuối tuần (Weekend)");
        OCCASIONS.put("TRAVEL", "Du lịch (Travel)");
        OCCASIONS.put("PARTY", "Tiệc nhẹ (Party)");
        OCCASIONS.put("SPECIAL", "Dịp đặc biệt (Special Occasion)");

        DISCOVERY_STYLES.put("MINIMALIST", "Minimalist");
        DISCOVERY_STYLES.put("CASUAL", "Casual");
        DISCOVERY_STYLES.put("ELEGANT", "Elegant");
        DISCOVERY_STYLES.put("STREETWEAR", "Streetwear");
        DISCOVERY_STYLES.put("CLASSIC", "Classic");
        DISCOVERY_STYLES.put("CONTEMPORARY", "Contemporary");
    }

    private final ProductRepository productRepository;
    private final WishlistRepository wishlistRepository;
    private final CustomerSearchHistoryRepository searchHistoryRepository;
    private final UserRepository userRepository;
    private final LoyaltyService loyaltyService;

    public SmartDiscoveryService(ProductRepository productRepository,
                                 WishlistRepository wishlistRepository,
                                 CustomerSearchHistoryRepository searchHistoryRepository,
                                 UserRepository userRepository,
                                 LoyaltyService loyaltyService) {
        this.productRepository = productRepository;
        this.wishlistRepository = wishlistRepository;
        this.searchHistoryRepository = searchHistoryRepository;
        this.userRepository = userRepository;
        this.loyaltyService = loyaltyService;
    }

    public record ScoredProduct(Product product, int score, String reason) {}

    @Transactional
    public List<ScoredProduct> discover(Long userId, String occasion, String styleTag, String color, String keyword) {
        boolean personalization = true;
        List<CustomerSearchHistory> recentHist = List.of();
        Set<Long> wishlistCategoryIds = new HashSet<>();
        Set<ProductStyle> wishlistStyles = new HashSet<>();

        if (userId != null) {
            LoyaltyAccount acc = loyaltyService.getOrCreateAccount(userId);
            personalization = acc.isPersonalizationEnabled();

            // Lưu lịch sử tìm kiếm nếu người dùng có nhập tiêu chí và bật cá nhân hóa
            if (personalization && (StringUtils.hasText(keyword) || StringUtils.hasText(occasion)
                    || StringUtils.hasText(styleTag) || StringUtils.hasText(color))) {
                userRepository.findById(userId).ifPresent(u -> {
                    CustomerSearchHistory h = new CustomerSearchHistory();
                    h.setUser(u);
                    h.setKeyword(trimOrNull(keyword));
                    h.setOccasion(trimOrNull(occasion));
                    h.setStyle(trimOrNull(styleTag));
                    h.setColor(trimOrNull(color));
                    searchHistoryRepository.save(h);
                });
            }

            if (personalization) {
                recentHist = searchHistoryRepository.findTop20ByUserIdOrderByCreatedAtDescIdDesc(userId);
                for (Wishlist w : wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId)) {
                    if (w.getProduct() != null) {
                        if (w.getProduct().getCategory() != null) wishlistCategoryIds.add(w.getProduct().getCategory().getId());
                        wishlistStyles.add(w.getProduct().getStyle());
                    }
                }
            }
        }

        List<Product> allActive = productRepository.findByActiveTrueOrderByIdDesc(PageRequest.of(0, 100)).getContent();
        String kwNorm = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;
        String colNorm = StringUtils.hasText(color) ? color.trim().toLowerCase(Locale.ROOT) : null;
        ProductStyle targetOccasionStyle = mapOccasionToStyle(occasion);
        ProductStyle targetStyleTag = mapDiscoveryStyle(styleTag);

        List<ScoredProduct> scored = new ArrayList<>();
        for (Product p : allActive) {
            int score = 0;
            List<String> reasons = new ArrayList<>();

            // 1. Lọc bắt buộc theo keyword/color nếu người dùng chọn
            if (kwNorm != null) {
                String hay = (p.getName() + " " + (p.getDescription() != null ? p.getDescription() : "")
                        + " " + (p.getCategory() != null ? p.getCategory().getName() : "")
                        + " " + (p.getMaterial() != null ? p.getMaterial() : "")).toLowerCase(Locale.ROOT);
                if (!hay.contains(kwNorm)) continue;
                score += 35;
                reasons.add("Khớp từ khóa");
            }

            if (colNorm != null) {
                boolean hasColor = p.getVariants().stream()
                        .map(ProductVariant::getColor)
                        .anyMatch(c -> c != null && c.toLowerCase(Locale.ROOT).contains(colNorm));
                if (!hasColor) continue;
                score += 25;
                reasons.add("Đúng tông màu " + color);
            }

            // 2. Chấm điểm theo Dịp mặc & Phong cách
            if (targetOccasionStyle != null) {
                if (p.getStyle() == targetOccasionStyle) {
                    score += 40;
                    reasons.add("Phù hợp dịp " + OCCASIONS.getOrDefault(occasion, occasion));
                } else {
                    score += 5;
                }
            }
            if (targetStyleTag != null) {
                if (p.getStyle() == targetStyleTag) {
                    score += 30;
                    reasons.add("Phong cách " + DISCOVERY_STYLES.getOrDefault(styleTag, styleTag));
                }
            }

            // 3. Cá nhân hóa thuần Java dựa trên Wishlist & Lịch sử tìm kiếm
            if (personalization) {
                if (p.getCategory() != null && wishlistCategoryIds.contains(p.getCategory().getId())) {
                    score += 15;
                    reasons.add("Tương tự sản phẩm bạn yêu thích");
                } else if (wishlistStyles.contains(p.getStyle())) {
                    score += 10;
                }
                for (CustomerSearchHistory h : recentHist) {
                    if (h.getKeyword() != null && p.getName().toLowerCase(Locale.ROOT).contains(h.getKeyword().toLowerCase(Locale.ROOT))) {
                        score += 12;
                        reasons.add("Gợi ý từ tìm kiếm gần đây");
                        break;
                    }
                }
            }

            if (p.isFeatured()) score += 8;
            if (p.isOnSale()) score += 4;

            // Nếu người dùng không lọc gì cả, trả về theo điểm giảm dần
            String topReason = reasons.isEmpty() ? p.getStyle().getLabel() : reasons.get(0);
            scored.add(new ScoredProduct(p, score, topReason));
        }

        scored.sort(Comparator.comparingInt(ScoredProduct::score).reversed()
                .thenComparing(s -> s.product().getId(), Comparator.reverseOrder()));
        return scored.stream().limit(24).toList();
    }

    @Transactional(readOnly = true)
    public List<CustomerSearchHistory> recentHistory(Long userId) {
        return userId == null ? List.of() : searchHistoryRepository.findTop20ByUserIdOrderByCreatedAtDescIdDesc(userId);
    }

    @Transactional
    public void clearHistory(Long userId) {
        searchHistoryRepository.deleteByUserId(userId);
    }

    private ProductStyle mapOccasionToStyle(String occasion) {
        if (!StringUtils.hasText(occasion)) return null;
        return switch (occasion.toUpperCase(Locale.ROOT)) {
            case "OFFICE" -> ProductStyle.OFFICE;
            case "PARTY", "SPECIAL" -> ProductStyle.DRESS;
            case "TRAVEL", "WEEKEND" -> ProductStyle.ACTIVE;
            case "EVERYDAY" -> ProductStyle.BASIC;
            default -> null;
        };
    }

    private ProductStyle mapDiscoveryStyle(String tag) {
        if (!StringUtils.hasText(tag)) return null;
        return switch (tag.toUpperCase(Locale.ROOT)) {
            case "MINIMALIST", "CASUAL" -> ProductStyle.BASIC;
            case "ELEGANT", "CONTEMPORARY" -> ProductStyle.DRESS;
            case "CLASSIC" -> ProductStyle.OFFICE;
            case "STREETWEAR" -> ProductStyle.ACTIVE;
            default -> null;
        };
    }

    private String trimOrNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
