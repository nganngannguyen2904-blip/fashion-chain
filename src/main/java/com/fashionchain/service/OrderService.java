package com.fashionchain.service;

import com.fashionchain.dto.CheckoutRequest;
import com.fashionchain.entity.*;
import com.fashionchain.entity.enums.*;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.*;
import com.fashionchain.security.AppUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class OrderService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter CODE_DATE = DateTimeFormatter.ofPattern("yyMMdd");

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final CartItemRepository cartItemRepository;
    private final BranchInventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final VoucherService voucherService;
    private final ShippingService shippingService;
    private final PaymentService paymentService;
    private final InventoryService inventoryService;
    public static final BigDecimal DEFAULT_GIFT_WRAP_FEE = new BigDecimal("25000");

    private final ProductColorService productColorService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private CarePassportService carePassportService;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private WardrobeService wardrobeService;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private LoyaltyService loyaltyService;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ReferralService referralService;

    @org.springframework.beans.factory.annotation.Autowired
    public OrderService(OrderRepository orderRepository,
                        OrderStatusHistoryRepository historyRepository,
                        CartItemRepository cartItemRepository,
                        BranchInventoryRepository inventoryRepository,
                        UserRepository userRepository,
                        NotificationService notificationService,
                        VoucherService voucherService,
                        ShippingService shippingService,
                        PaymentService paymentService,
                        InventoryService inventoryService,
                        ProductColorService productColorService) {
        this.orderRepository = orderRepository;
        this.historyRepository = historyRepository;
        this.cartItemRepository = cartItemRepository;
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.voucherService = voucherService;
        this.shippingService = shippingService;
        this.paymentService = paymentService;
        this.inventoryService = inventoryService;
        this.productColorService = productColorService;
    }

    public OrderService(OrderRepository orderRepository,
                        OrderStatusHistoryRepository historyRepository,
                        CartItemRepository cartItemRepository,
                        BranchInventoryRepository inventoryRepository,
                        UserRepository userRepository,
                        NotificationService notificationService,
                        VoucherService voucherService,
                        ShippingService shippingService,
                        PaymentService paymentService,
                        InventoryService inventoryService) {
        this(orderRepository, historyRepository, cartItemRepository, inventoryRepository, userRepository,
                notificationService, voucherService, shippingService, paymentService, inventoryService, null);
    }

    /**
     * Đặt hàng: GIỮ NGUYÊN nghiệp vụ phân nhóm theo chi nhánh (mỗi chi nhánh 1 đơn riêng).
     * Kiểm đủ hàng toàn giỏ -> khóa voucher nguyên tử (nếu có) -> trừ kho nguyên tử -> tạo đơn, thanh toán, lịch sử kho & trạng thái.
     * Lỗi ở bất kỳ đơn nào -> rollback toàn bộ.
     */
    @Transactional
    public List<Order> checkout(Long userId, CheckoutRequest req) {
        List<CartItem> cart = cartItemRepository.findByUserId(userId);
        if (cart.isEmpty()) {
            throw new BusinessException("Giỏ hàng trống");
        }
        Map<StoreBranch, List<CartItem>> byBranch = new TreeMap<>(Comparator.comparing(StoreBranch::getId));
        cart.forEach(c -> byBranch.computeIfAbsent(c.getBranch(), k -> new ArrayList<>()).add(c));

        Map<String, Integer> stock = new HashMap<>(); // "branchId:variantId" -> qty
        inventoryRepository.findByVariantIdIn(cart.stream().map(c -> c.getVariant().getId()).toList())
                .forEach(r -> stock.put(r.getBranch().getId() + ":" + r.getVariant().getId(), r.getQuantity()));
        byBranch.forEach((branch, items) -> {
            if (!branch.isActive()) {
                throw new BusinessException(branch.getName() + " đang tạm ngưng, vui lòng đổi chi nhánh trong giỏ hàng");
            }
            items.forEach(c -> {
                if (stock.getOrDefault(branch.getId() + ":" + c.getVariant().getId(), 0) < c.getQuantity()) {
                    throw notEnough(c, branch);
                }
            });
        });

        DeliveryMethod deliveryMethod = req.getDeliveryMethod() == null ? DeliveryMethod.STANDARD : req.getDeliveryMethod();
        PaymentMethod paymentMethod = req.getPaymentMethod() == null ? PaymentMethod.COD : req.getPaymentMethod();

        BigDecimal totalShipping = byBranch.values().stream()
                .map(branchItems -> {
                    BigDecimal sub = branchItems.stream()
                            .map(c -> c.getVariant().getProduct().getPrice().multiply(BigDecimal.valueOf(c.getQuantity())))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return shippingService.calculateFee(sub, deliveryMethod);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Kiểm tra & khóa lượt voucher nguyên tử (nếu khách có nhập mã, hỗ trợ cả PERCENT, FIXED và FREESHIP)
        VoucherService.ClaimedVoucher claimed = StringUtils.hasText(req.getVoucherCode())
                ? voucherService.claimForCheckout(userId, req.getVoucherCode(), cart, totalShipping)
                : null;

        BigDecimal cartGrandSubtotal = cart.stream()
                .map(c -> c.getVariant().getProduct().getPrice().multiply(BigDecimal.valueOf(c.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remainingDiscount = claimed == null ? BigDecimal.ZERO : claimed.discountAmount();

        Map<Long, String> variantImages = productColorService != null
                ? productColorService.resolveVariantImages(cart.stream().map(CartItem::getVariant).toList())
                : Map.of();

        List<Order> orders = new ArrayList<>();
        List<Map.Entry<StoreBranch, List<CartItem>>> entries = new ArrayList<>(byBranch.entrySet());

        for (int idx = 0; idx < entries.size(); idx++) {
            StoreBranch branch = entries.get(idx).getKey();
            List<CartItem> items = entries.get(idx).getValue();

            Map<Long, Integer> beforeStockMap = new HashMap<>();
            for (CartItem c : items) {
                int before = stock.getOrDefault(branch.getId() + ":" + c.getVariant().getId(), 0);
                beforeStockMap.put(c.getVariant().getId(), before);
                if (inventoryRepository.decreaseStock(branch.getId(), c.getVariant().getId(), c.getQuantity()) == 0) {
                    throw notEnough(c, branch);
                }
            }

            Order order = new Order();
            order.setCode(newCode());
            order.setUser(userRepository.getReferenceById(userId));
            order.setBranch(branch);
            order.setDeliveryMethod(deliveryMethod);
            order.setPaymentMethod(paymentMethod);
            order.setPaymentStatus(PaymentStatus.UNPAID);
            order.setShipName(req.getShipName().trim());
            order.setShipPhone(req.getShipPhone().trim());
            order.setShipAddress(deliveryMethod == DeliveryMethod.PICKUP
                    ? "Nhận tại " + branch.getName() + " (" + branch.getAddress() + ")"
                    : req.getShipAddress().trim());
            order.setNote(StringUtils.hasText(req.getNote()) ? req.getNote().trim() : null);

            // NẾP Gift Mode (lưu thông tin quà tặng & phí gói quà do backend tính bằng BigDecimal)
            if (req.isGift()) {
                order.setGift(true);
                order.setGiftRecipientName(StringUtils.hasText(req.getGiftRecipientName()) ? req.getGiftRecipientName().trim() : req.getShipName().trim());
                order.setGiftRecipientPhone(StringUtils.hasText(req.getGiftRecipientPhone()) ? req.getGiftRecipientPhone().trim() : req.getShipPhone().trim());
                order.setGiftMessage(StringUtils.hasText(req.getGiftMessage()) ? req.getGiftMessage().trim() : null);
                order.setHidePriceOnSlip(req.isHidePriceOnSlip());
                order.setGiftWrap(req.isGiftWrap());
                if (req.isGiftWrap()) {
                    boolean freeWrapForTier = false;
                    if (loyaltyService != null) {
                        LoyaltyTier tier = loyaltyService.getOrCreateAccount(userId).getTier();
                        freeWrapForTier = (tier == LoyaltyTier.GOLD || tier == LoyaltyTier.ELITE);
                    }
                    order.setGiftWrapFee(freeWrapForTier ? BigDecimal.ZERO : DEFAULT_GIFT_WRAP_FEE);
                }
            }

            for (CartItem c : items) {
                OrderItem item = new OrderItem();
                item.setVariant(c.getVariant());
                item.setProductName(c.getVariant().getProduct().getName());
                item.setColor(c.getVariant().getColor());
                item.setSize(c.getVariant().getSize());
                item.setSku(c.getVariant().getSku());
                item.setImageUrl(variantImages.getOrDefault(c.getVariant().getId(), c.getVariant().getProduct().getImageUrl()));
                item.setUnitPrice(c.getVariant().getProduct().getPrice());
                item.setQuantity(c.getQuantity());
                if (carePassportService != null) {
                    item.setCareSnapshot(carePassportService.buildSnapshot(c.getVariant().getProduct()));
                }
                order.addItem(item);
            }
            BigDecimal subtotal = order.getItems().stream()
                    .map(OrderItem::getLineTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            order.setTotal(subtotal);

            // Phân bổ giảm giá voucher theo tỷ trọng từng đơn chi nhánh
            BigDecimal orderDiscount = BigDecimal.ZERO;
            if (claimed != null && remainingDiscount.compareTo(BigDecimal.ZERO) > 0) {
                boolean isLast = (idx == entries.size() - 1);
                if (isLast || cartGrandSubtotal.compareTo(BigDecimal.ZERO) == 0) {
                    orderDiscount = remainingDiscount.min(subtotal);
                } else {
                    orderDiscount = claimed.discountAmount()
                            .multiply(subtotal)
                            .divide(cartGrandSubtotal, 0, RoundingMode.HALF_UP)
                            .min(remainingDiscount)
                            .min(subtotal);
                }
                remainingDiscount = remainingDiscount.subtract(orderDiscount);
                order.setVoucherCode(claimed.code());
                order.setDiscountAmount(orderDiscount);
            }

            order.setShippingFee(shippingService.calculateFee(subtotal, deliveryMethod));
            orderRepository.save(order);

            // Lưu lịch sử trạng thái khởi tạo
            recordHistory(order, null, OrderStatus.PENDING, userId,
                    deliveryMethod == DeliveryMethod.PICKUP ? "Đặt hàng nhận tại cửa hàng" : "Đặt hàng thành công");

            // Lưu giao dịch thanh toán & lịch sử dùng voucher
            paymentService.createForOrder(order);
            if (claimed != null && orderDiscount.compareTo(BigDecimal.ZERO) > 0) {
                voucherService.recordUsage(claimed.voucherId(), userId, order, orderDiscount);
            }

            // Ghi lịch sử biến động kho & kiểm tra cảnh báo tồn kho thấp
            for (CartItem c : items) {
                int before = beforeStockMap.getOrDefault(c.getVariant().getId(), c.getQuantity());
                inventoryService.recordSystemMovement(branch.getId(), c.getVariant().getId(),
                        InventoryTransactionType.SALE, before, -c.getQuantity(), before - c.getQuantity(),
                        userId, "ORDER", order.getId(), "Xuất bán đơn hàng " + order.getCode());
            }

            notificationService.notifyBranchStaff(branch.getId(), "Có đơn hàng mới " + order.getCode(),
                    "/admin/orders/" + order.getId(), NotificationType.ORDER);
            orders.add(order);
        }
        cartItemRepository.deleteByUserId(userId);
        return orders;
    }

    private static BusinessException notEnough(CartItem c, StoreBranch branch) {
        return new BusinessException(HttpStatus.CONFLICT, c.getVariant().getProduct().getName() + " (" + c.getVariant().getColor()
                + "/" + c.getVariant().getSize() + ") không đủ hàng tại " + branch.getName()
                + ", vui lòng giảm số lượng hoặc đổi chi nhánh");
    }

    @Transactional(readOnly = true)
    public Page<Order> listForCustomer(Long userId, Pageable pageable) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Order> listForCustomer(Long userId, OrderStatus status, Pageable pageable) {
        if (status == null) {
            return orderRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        }
        return orderRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status, pageable);
    }

    /** 404 (không phải 403) với đơn của người khác để không lộ đơn đó tồn tại. */
    @Transactional(readOnly = true)
    public Order getForCustomer(Long userId, Long orderId) {
        return orderRepository.findWithItemsById(orderId)
                .filter(o -> o.getUser().getId().equals(userId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));
    }

    @Transactional(readOnly = true)
    public List<OrderStatusHistory> statusHistory(Long orderId) {
        return historyRepository.findByOrderIdOrderByCreatedAtAscIdAsc(orderId);
    }

    @Transactional
    public void cancelByCustomer(Long userId, Long orderId) {
        Order order = getForCustomer(userId, orderId);
        Long branchId = order.getBranch().getId();
        String code = order.getCode();
        moveTo(order, OrderStatus.CANCELLED, userId, "Khách hàng chủ động hủy đơn");
        notificationService.notifyBranchStaff(branchId, "Khách đã hủy đơn " + code,
                "/admin/orders/" + orderId, NotificationType.ORDER);
    }

    @Transactional(readOnly = true)
    public Page<Order> listForStaff(AppUserDetails actor, Long branchId, OrderStatus status, Pageable pageable) {
        Long scope = actor.hasRole(Role.ADMIN) ? branchId : actor.branchId();
        return orderRepository.adminSearch(scope, status, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Order> listForStaffAdvanced(AppUserDetails actor, Long branchId, OrderStatus status,
                                            String keyword, LocalDate fromDate, LocalDate toDate, Pageable pageable) {
        Long scope = actor.hasRole(Role.ADMIN) ? branchId : actor.branchId();
        String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
        LocalDateTime from = fromDate == null ? null : fromDate.atStartOfDay();
        LocalDateTime to = toDate == null ? null : toDate.plusDays(1).atStartOfDay();
        return orderRepository.adminSearchAdvanced(scope, status, kw, from, to, pageable);
    }

    @Transactional(readOnly = true)
    public Order getForStaff(AppUserDetails actor, Long orderId) {
        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));
        requireBranchStaff(actor, order.getBranch().getId());
        return order;
    }

    /** Nhân viên/quản lý xử lý đơn của chi nhánh mình; ADMIN xử lý mọi chi nhánh. */
    @Transactional
    public Order updateStatus(AppUserDetails actor, Long orderId, OrderStatus target) {
        return updateStatus(actor, orderId, target, null, null);
    }

    @Transactional
    public Order updateStatus(AppUserDetails actor, Long orderId, OrderStatus target, String note, String trackingCode) {
        Order order = getForStaff(actor, orderId);
        if (StringUtils.hasText(trackingCode)) {
            order.setTrackingCode(trackingCode.trim());
        } else if (!StringUtils.hasText(order.getTrackingCode())
                && order.getDeliveryMethod() != DeliveryMethod.PICKUP
                && (target == OrderStatus.SHIPPING || target == OrderStatus.DELIVERED || target == OrderStatus.COMPLETED)) {
            String suffix = order.getCode() != null ? order.getCode().replaceFirst("^FC", "") : String.valueOf(order.getId());
            order.setTrackingCode("GHN-" + suffix);
        }
        Long customerId = order.getUser().getId();
        String code = order.getCode();
        moveTo(order, target, actor.id(), note);
        if (target == OrderStatus.COMPLETED) {
            if (order.getPaymentMethod() == PaymentMethod.COD) {
                paymentService.markOrderCodPaid(order);
            }
            if (wardrobeService != null) wardrobeService.syncFromCompletedOrder(order);
            if (loyaltyService != null) loyaltyService.awardForCompletedOrder(order);
            if (referralService != null) referralService.rewardIfEligibleOnOrderCompleted(order);
        }
        notificationService.notify(customerId, "Đơn hàng " + code + ": " + target.getLabel(),
                "/orders/" + orderId, NotificationType.ORDER);
        return order;
    }

    private void moveTo(Order order, OrderStatus target, Long actorId, String note) {
        OrderStatus oldStatus = order.getStatus();
        if (!oldStatus.canMoveTo(target)) {
            throw new BusinessException("Không thể chuyển đơn từ \"" + oldStatus.getLabel()
                    + "\" sang \"" + target.getLabel() + "\"");
        }
        if (target == OrderStatus.CANCELLED) {
            Long branchId = order.getBranch().getId();
            Long orderId = order.getId();
            String code = order.getCode();
            List<OrderItem> items = List.copyOf(order.getItems());
            order.setStatus(target);
            orderRepository.saveAndFlush(order); // increaseStock xóa persistence context: lưu trạng thái trước
            recordHistory(order, oldStatus, target, actorId, note);
            for (OrderItem item : items) {
                if (item.getVariant() != null) {
                    int before = inventoryRepository.findByVariantIdAndBranchId(item.getVariant().getId(), branchId)
                            .map(BranchInventory::getQuantity).orElse(0);
                    inventoryRepository.increaseStock(branchId, item.getVariant().getId(), item.getQuantity());
                    inventoryService.recordSystemMovement(branchId, item.getVariant().getId(),
                            InventoryTransactionType.ORDER_CANCEL, before, item.getQuantity(), before + item.getQuantity(),
                            actorId, "ORDER", orderId, "Hoàn kho do hủy đơn " + code);
                }
            }
            return;
        }
        order.setStatus(target);
        recordHistory(order, oldStatus, target, actorId, note);
    }

    private void recordHistory(Order order, OrderStatus oldStatus, OrderStatus newStatus, Long actorId, String note) {
        OrderStatusHistory h = new OrderStatusHistory();
        h.setOrder(order);
        h.setOldStatus(oldStatus);
        h.setNewStatus(newStatus);
        if (actorId != null) {
            h.setChangedBy(userRepository.getReferenceById(actorId));
        }
        h.setNote(StringUtils.hasText(note) ? note.trim() : null);
        historyRepository.save(h);
    }

    private static void requireBranchStaff(AppUserDetails actor, Long branchId) {
        if (!actor.hasRole(Role.ADMIN) && !branchId.equals(actor.branchId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Đơn hàng thuộc chi nhánh khác");
        }
    }

    private String newCode() {
        String prefix = "FC" + LocalDate.now().format(CODE_DATE);
        String code;
        do {
            code = prefix + String.format("%04d", RANDOM.nextInt(10_000));
        } while (orderRepository.existsByCode(code));
        return code;
    }
}
