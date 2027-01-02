package com.fashionchain.service;

import com.fashionchain.entity.Order;
import com.fashionchain.entity.OrderItem;
import com.fashionchain.entity.WardrobeItem;
import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.OrderRepository;
import com.fashionchain.repository.WardrobeItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class WardrobeService {

    private final WardrobeItemRepository wardrobeItemRepository;
    private final OrderRepository orderRepository;

    public WardrobeService(WardrobeItemRepository wardrobeItemRepository, OrderRepository orderRepository) {
        this.wardrobeItemRepository = wardrobeItemRepository;
        this.orderRepository = orderRepository;
    }

    /** Tự động thêm sản phẩm vào Tủ đồ cá nhân khi đơn hàng hoàn thành (COMPLETED). */
    @Transactional
    public void syncFromCompletedOrder(Order order) {
        if (order == null || order.getStatus() != OrderStatus.COMPLETED || order.getUser() == null) {
            return;
        }
        Order loaded = orderRepository.findWithItemsById(order.getId()).orElse(order);
        Long userId = loaded.getUser().getId();
        LocalDateTime purchasedAt = loaded.getCreatedAt() != null ? loaded.getCreatedAt() : LocalDateTime.now();

        for (OrderItem oi : loaded.getItems()) {
            if (oi.getId() == null || wardrobeItemRepository.existsByUserIdAndOrderItemId(userId, oi.getId())) {
                continue;
            }
            WardrobeItem wi = new WardrobeItem();
            wi.setUser(loaded.getUser());
            wi.setOrder(loaded);
            wi.setOrderItemId(oi.getId());
            if (oi.getVariant() != null) {
                wi.setVariant(oi.getVariant());
                wi.setProduct(oi.getVariant().getProduct());
                if (oi.getVariant().getProduct() != null && oi.getVariant().getProduct().getCategory() != null) {
                    wi.setCategoryName(oi.getVariant().getProduct().getCategory().getName());
                }
            }
            wi.setProductName(oi.getProductName());
            wi.setColor(oi.getColor());
            wi.setSize(oi.getSize());
            wi.setImageUrl(oi.getImageUrl());
            wi.setPurchasedAt(purchasedAt);
            wardrobeItemRepository.save(wi);
        }
    }

    /** Đồng bộ các đơn COMPLETED cũ của khách khi lần đầu mở Tủ đồ cá nhân. */
    @Transactional
    public void ensureSyncedForUser(Long userId) {
        List<Order> completed = orderRepository.findByUserIdAndStatusOrderByCreatedAtDesc(
                userId, OrderStatus.COMPLETED, org.springframework.data.domain.PageRequest.of(0, 50)).getContent();
        for (Order o : completed) {
            syncFromCompletedOrder(o);
        }
    }

    /** Khi đơn hàng được xác nhận trả hàng/hoàn tiền, đánh dấu các món trong tủ đồ là đã hoàn trả. */
    @Transactional
    public void markReturnedForOrder(Long orderId) {
        List<WardrobeItem> items = wardrobeItemRepository.findByOrderId(orderId);
        for (WardrobeItem item : items) {
            item.setReturned(true);
        }
        wardrobeItemRepository.saveAll(items);
    }

    @Transactional(readOnly = true)
    public List<WardrobeItem> listForCustomer(Long userId, String category, String color, String keyword, boolean includeHidden) {
        String catNorm = StringUtils.hasText(category) ? category.trim().toLowerCase(Locale.ROOT) : null;
        String colNorm = StringUtils.hasText(color) ? color.trim().toLowerCase(Locale.ROOT) : null;
        String kwNorm = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;

        return wardrobeItemRepository.findByUserIdOrderByPurchasedAtDescIdDesc(userId).stream()
                .filter(i -> includeHidden || !i.isHidden())
                .filter(i -> catNorm == null || (i.getCategoryName() != null && i.getCategoryName().toLowerCase(Locale.ROOT).contains(catNorm)))
                .filter(i -> colNorm == null || i.getColor().toLowerCase(Locale.ROOT).contains(colNorm))
                .filter(i -> kwNorm == null || i.getProductName().toLowerCase(Locale.ROOT).contains(kwNorm))
                .toList();
    }

    @Transactional
    public WardrobeItem toggleFavorite(Long userId, Long wardrobeItemId) {
        WardrobeItem item = wardrobeItemRepository.findByIdAndUserId(wardrobeItemId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong tủ đồ"));
        item.setFavorite(!item.isFavorite());
        return wardrobeItemRepository.save(item);
    }

    @Transactional
    public WardrobeItem toggleHidden(Long userId, Long wardrobeItemId) {
        WardrobeItem item = wardrobeItemRepository.findByIdAndUserId(wardrobeItemId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm trong tủ đồ"));
        item.setHidden(!item.isHidden());
        return wardrobeItemRepository.save(item);
    }
}
