package com.fashionchain.service;

import com.fashionchain.dto.CartView;
import com.fashionchain.dto.CartView.BranchGroup;
import com.fashionchain.dto.CartView.CartLine;
import com.fashionchain.entity.BranchInventory;
import com.fashionchain.entity.CartItem;
import com.fashionchain.entity.Product;
import com.fashionchain.entity.ProductVariant;
import com.fashionchain.entity.StoreBranch;
import com.fashionchain.entity.enums.DeliveryMethod;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.CartItemRepository;
import com.fashionchain.repository.ProductVariantRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.GuestCartCookie.GuestLine;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

/**
 * Giỏ hàng lưu DB theo user. Mỗi dòng (một biến thể) gắn một chi nhánh lấy hàng và không được vượt tồn của
 * chi nhánh đó; lúc đặt hàng mỗi chi nhánh thành một đơn (OrderService.checkout).
 */
@Service
public class CartService {

    static final int MAX_PER_LINE = 99;

    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository variantRepository;
    private final BranchInventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final ProductColorService productColorService;
    private final ShippingService shippingService;

    public CartService(CartItemRepository cartItemRepository, ProductVariantRepository variantRepository,
                       BranchInventoryRepository inventoryRepository, UserRepository userRepository,
                       ProductColorService productColorService, ShippingService shippingService) {
        this.cartItemRepository = cartItemRepository;
        this.variantRepository = variantRepository;
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
        this.productColorService = productColorService;
        this.shippingService = shippingService;
    }

    @Transactional(readOnly = true)
    public CartView view(Long userId) {
        List<CartItem> items = cartItemRepository.findByUserId(userId);
        Map<Long, Map<Long, Integer>> stock = new HashMap<>(); // variantId -> branchId -> qty
        inventoryRepository.findByVariantIdIn(items.stream().map(i -> i.getVariant().getId()).toList()).stream()
                .filter(r -> r.getBranch().isActive())
                .forEach(r -> stock.computeIfAbsent(r.getVariant().getId(), k -> new HashMap<>()).put(r.getBranch().getId(), r.getQuantity()));

        Map<Long, String> variantImages = productColorService.resolveVariantImages(
                items.stream().map(CartItem::getVariant).toList());

        Map<StoreBranch, List<CartLine>> byBranch = new TreeMap<>(Comparator.comparing(StoreBranch::getId));
        for (CartItem item : items) {
            ProductVariant v = item.getVariant();
            Product p = v.getProduct();
            StoreBranch b = item.getBranch();
            Map<Long, Integer> s = stock.getOrDefault(v.getId(), Map.of());
            String lineImage = variantImages.getOrDefault(v.getId(), p.getImageUrl());
            byBranch.computeIfAbsent(b, k -> new ArrayList<>()).add(new CartLine(v.getId(), p.getName(), p.getSlug(),
                    lineImage, v.getColor(), v.getSize(), p.getPrice(), item.getQuantity(),
                    p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())),
                    s.values().stream().mapToInt(Integer::intValue).sum(), s, b.getId(), b.getName()));
        }
        List<BranchGroup> groups = byBranch.entrySet().stream().map(e -> {
            BigDecimal subtotal = e.getValue().stream().map(CartLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            return new BranchGroup(e.getKey().getId(), e.getKey().getName(), e.getValue(), subtotal,
                    shippingService.calculateFee(subtotal, DeliveryMethod.STANDARD));
        }).toList();
        return new CartView(groups,
                groups.stream().map(BranchGroup::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add),
                groups.stream().map(BranchGroup::shippingFee).reduce(BigDecimal.ZERO, BigDecimal::add),
                items.stream().mapToInt(CartItem::getQuantity).sum());
    }

    /** Số dòng trong giỏ (badge trên icon giỏ hàng). */
    @Transactional(readOnly = true)
    public long lineCount(Long userId) {
        return cartItemRepository.countByUserId(userId);
    }

    /** Thêm vào giỏ, để hệ thống tự chọn chi nhánh. */
    @Transactional
    public void addItem(Long userId, Long variantId, int quantity) {
        addItem(userId, variantId, quantity, null);
    }

    /**
     * branchId null = giữ chi nhánh cũ của dòng nếu còn đủ, không thì chọn chi nhánh còn nhiều nhất.
     * Thêm cùng biến thể với chi nhánh khác -> chuyển cả dòng sang chi nhánh đó.
     */
    @Transactional
    public void addItem(Long userId, Long variantId, int quantity, Long branchId) {
        validateQuantity(quantity);
        ProductVariant variant = sellableVariant(variantId);
        CartItem item = cartItemRepository.findByUserIdAndVariantId(userId, variantId).orElseGet(() -> {
            CartItem c = new CartItem();
            c.setUser(userRepository.getReferenceById(userId));
            c.setVariant(variant);
            return c;
        });
        int newQuantity = item.getQuantity() + quantity;
        validateQuantity(newQuantity);
        List<BranchInventory> stock = activeStock(variantId);
        Long target = branchId;
        if (target == null && item.getBranch() != null && qtyAt(stock, item.getBranch().getId()) >= newQuantity) {
            target = item.getBranch().getId();
        }
        item.setBranch(requireStock(stock, target, newQuantity));
        item.setQuantity(newQuantity);
        cartItemRepository.save(item);
    }

    @Transactional
    public void updateQuantity(Long userId, Long variantId, int quantity) {
        validateQuantity(quantity);
        CartItem item = line(userId, variantId);
        requireStock(activeStock(variantId), item.getBranch().getId(), quantity);
        item.setQuantity(quantity);
    }

    /** Đổi chi nhánh lấy hàng của một dòng; chi nhánh mới phải đủ số lượng đang có. */
    @Transactional
    public void changeBranch(Long userId, Long variantId, Long branchId) {
        CartItem item = line(userId, variantId);
        item.setBranch(requireStock(activeStock(variantId), branchId, item.getQuantity()));
    }

    @Transactional
    public void remove(Long userId, Long variantId) {
        cartItemRepository.findByUserIdAndVariantId(userId, variantId).ifPresent(cartItemRepository::delete);
    }

    /** Xem giỏ hàng cho khách vãng lai (đọc tồn kho & ảnh màu thật từ DB). */
    @Transactional(readOnly = true)
    public CartView viewGuest(List<GuestLine> guestLines) {
        if (guestLines == null || guestLines.isEmpty()) {
            return new CartView(List.of(), BigDecimal.ZERO, BigDecimal.ZERO, 0);
        }
        List<Long> variantIds = guestLines.stream().map(GuestLine::variantId).distinct().toList();
        Map<Long, ProductVariant> variantMap = new HashMap<>();
        variantRepository.findAllById(variantIds).stream()
                .filter(v -> v.getProduct().isActive())
                .forEach(v -> variantMap.put(v.getId(), v));
        if (variantMap.isEmpty()) {
            return new CartView(List.of(), BigDecimal.ZERO, BigDecimal.ZERO, 0);
        }

        Map<Long, Map<Long, Integer>> stock = new HashMap<>();
        Map<Long, StoreBranch> activeBranches = new HashMap<>();
        inventoryRepository.findByVariantIdIn(new ArrayList<>(variantMap.keySet())).stream()
                .filter(r -> r.getBranch().isActive())
                .forEach(r -> {
                    activeBranches.put(r.getBranch().getId(), r.getBranch());
                    stock.computeIfAbsent(r.getVariant().getId(), k -> new HashMap<>())
                            .put(r.getBranch().getId(), r.getQuantity());
                });

        Map<Long, String> variantImages = productColorService.resolveVariantImages(variantMap.values());
        Map<StoreBranch, List<CartLine>> byBranch = new TreeMap<>(Comparator.comparing(StoreBranch::getId));
        int totalQty = 0;

        for (GuestLine gl : guestLines) {
            ProductVariant v = variantMap.get(gl.variantId());
            if (v == null) continue;
            Product p = v.getProduct();
            Map<Long, Integer> s = stock.getOrDefault(v.getId(), Map.of());
            StoreBranch b = (gl.branchId() != null && activeBranches.containsKey(gl.branchId()))
                    ? activeBranches.get(gl.branchId())
                    : activeBranches.values().stream()
                            .max(Comparator.comparingInt(br -> s.getOrDefault(br.getId(), 0)))
                            .orElse(null);
            if (b == null) continue;
            String lineImage = variantImages.getOrDefault(v.getId(), p.getImageUrl());
            int qty = Math.max(1, Math.min(MAX_PER_LINE, gl.quantity()));
            totalQty += qty;
            byBranch.computeIfAbsent(b, k -> new ArrayList<>()).add(new CartLine(
                    v.getId(), p.getName(), p.getSlug(), lineImage, v.getColor(), v.getSize(),
                    p.getPrice(), qty, p.getPrice().multiply(BigDecimal.valueOf(qty)),
                    s.values().stream().mapToInt(Integer::intValue).sum(), s, b.getId(), b.getName()));
        }

        List<BranchGroup> groups = byBranch.entrySet().stream().map(e -> {
            BigDecimal subtotal = e.getValue().stream().map(CartLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            return new BranchGroup(e.getKey().getId(), e.getKey().getName(), e.getValue(), subtotal,
                    shippingService.calculateFee(subtotal, DeliveryMethod.STANDARD));
        }).toList();
        return new CartView(groups,
                groups.stream().map(BranchGroup::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add),
                groups.stream().map(BranchGroup::shippingFee).reduce(BigDecimal.ZERO, BigDecimal::add),
                totalQty);
    }

    /** Kiểm tra tồn kho thực tế trước khi lưu vào cookie giỏ hàng khách vãng lai. */
    @Transactional(readOnly = true)
    public GuestLine validateGuestLine(Long variantId, int quantity, Long branchId) {
        validateQuantity(quantity);
        sellableVariant(variantId);
        StoreBranch branch = requireStock(activeStock(variantId), branchId, quantity);
        return new GuestLine(variantId, quantity, branch.getId());
    }

    /** Gộp giỏ hàng khách vãng lai vào giỏ DB khi khách đăng nhập. */
    @Transactional
    public void mergeGuestCart(Long userId, List<GuestLine> guestLines) {
        if (guestLines == null || guestLines.isEmpty()) return;
        for (GuestLine gl : guestLines) {
            try {
                addItem(userId, gl.variantId(), gl.quantity(), gl.branchId());
            } catch (BusinessException ignored) {
            }
        }
    }

    private CartItem line(Long userId, Long variantId) {
        return cartItemRepository.findByUserIdAndVariantId(userId, variantId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Sản phẩm không có trong giỏ"));
    }

    private ProductVariant sellableVariant(Long variantId) {
        return variantRepository.findById(variantId)
                .filter(v -> v.getProduct().isActive())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Sản phẩm không tồn tại hoặc đã ngừng bán"));
    }

    /** Tồn của biến thể tại các chi nhánh đang hoạt động, theo id chi nhánh tăng dần. */
    private List<BranchInventory> activeStock(Long variantId) {
        return inventoryRepository.findByVariantId(variantId).stream()
                .filter(r -> r.getBranch().isActive())
                .sorted(Comparator.comparing(r -> r.getBranch().getId()))
                .toList();
    }

    private static int qtyAt(List<BranchInventory> stock, Long branchId) {
        return stock.stream().filter(r -> r.getBranch().getId().equals(branchId)).mapToInt(BranchInventory::getQuantity).sum();
    }

    /** branchId null = chi nhánh còn nhiều nhất (bằng nhau thì id nhỏ hơn). Trả về chi nhánh đủ hàng hoặc báo lỗi. */
    private static StoreBranch requireStock(List<BranchInventory> stock, Long branchId, int quantity) {
        BranchInventory row = branchId == null
                ? stock.stream().max(Comparator.comparingInt(BranchInventory::getQuantity)
                        .thenComparing(r -> -r.getBranch().getId())).orElse(null)
                : stock.stream().filter(r -> r.getBranch().getId().equals(branchId)).findFirst().orElse(null);
        if (row == null) {
            throw new BusinessException(branchId == null ? "Sản phẩm này tạm hết hàng" : "Chi nhánh không tồn tại hoặc đang tạm ngưng");
        }
        if (row.getQuantity() < quantity) {
            throw new BusinessException(row.getQuantity() == 0
                    ? row.getBranch().getName() + " đã hết sản phẩm này"
                    : "Chỉ còn " + row.getQuantity() + " sản phẩm tại " + row.getBranch().getName());
        }
        return row.getBranch();
    }

    private static void validateQuantity(int quantity) {
        if (quantity < 1 || quantity > MAX_PER_LINE) {
            throw new BusinessException("Số lượng phải từ 1 đến " + MAX_PER_LINE);
        }
    }
}
