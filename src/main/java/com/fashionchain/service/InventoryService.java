package com.fashionchain.service;

import com.fashionchain.entity.BranchInventory;
import com.fashionchain.entity.InventoryTransaction;
import com.fashionchain.entity.enums.InventoryTransactionType;
import com.fashionchain.entity.enums.NotificationType;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.InventoryTransactionRepository;
import com.fashionchain.repository.StoreBranchRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.repository.WishlistRepository;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.security.BranchScope;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class InventoryService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyMMdd");

    private final BranchInventoryRepository inventoryRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final StoreBranchRepository branchRepository;
    private final NotificationService notificationService;
    private final WishlistRepository wishlistRepository;

    @Autowired
    public InventoryService(BranchInventoryRepository inventoryRepository,
                            InventoryTransactionRepository transactionRepository,
                            UserRepository userRepository,
                            StoreBranchRepository branchRepository,
                            NotificationService notificationService,
                            WishlistRepository wishlistRepository) {
        this.inventoryRepository = inventoryRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.notificationService = notificationService;
        this.wishlistRepository = wishlistRepository;
    }

    /** Constructor rút gọn cho unit test cũ. */
    public InventoryService(BranchInventoryRepository inventoryRepository) {
        this(inventoryRepository, null, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public Page<BranchInventory> list(Long branchId, String keyword, Pageable pageable) {
        return inventoryRepository.searchByBranch(branchId, blankToNull(keyword), pageable);
    }

    @Transactional(readOnly = true)
    public Page<BranchInventory> searchAdvanced(Long branchId, String keyword, String stockFilter, Pageable pageable) {
        return inventoryRepository.searchAdvanced(branchId, blankToNull(keyword), blankToNull(stockFilter), pageable);
    }

    @Transactional(readOnly = true)
    public Page<InventoryTransaction> listTransactions(Long branchId, InventoryTransactionType type,
                                                       String keyword, Pageable pageable) {
        return transactionRepository.search(branchId, type, blankToNull(keyword), pageable);
    }

    @Transactional(readOnly = true)
    public List<BranchInventory> lowStockAlerts(Long branchId, int limit) {
        return inventoryRepository.findLowStockAlerts(branchId, PageRequest.of(0, limit));
    }

    @Transactional
    public void setQuantity(AppUserDetails actor, Long branchId, Long variantId, int quantity) {
        setQuantity(actor, branchId, variantId, quantity, null, null);
    }

    @Transactional
    public void setQuantity(AppUserDetails actor, Long branchId, Long variantId, int quantity,
                            Integer threshold, String reason) {
        BranchScope.requireManage(actor, branchId);
        if (quantity < 0) {
            throw new BusinessException("Số lượng không được âm");
        }
        if (threshold != null && threshold < 0) {
            throw new BusinessException("Ngưỡng cảnh báo không được âm");
        }
        BranchInventory row = inventoryRepository.findByVariantIdAndBranchId(variantId, branchId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy dòng tồn kho"));
        int before = row.getQuantity();
        int diff = quantity - before;
        row.setQuantity(quantity);
        if (threshold != null) {
            row.setLowStockThreshold(threshold);
        }
        if (diff != 0 && transactionRepository != null && row.getBranch() != null && row.getVariant() != null) {
            InventoryTransactionType type = diff > 0
                    ? (before == 0 ? InventoryTransactionType.IMPORT : InventoryTransactionType.ADJUSTMENT)
                    : InventoryTransactionType.ADJUSTMENT;
            String note = StringUtils.hasText(reason) ? reason.trim() : "Cập nhật tồn kho trực tiếp";
            recordLedger(row, type, before, diff, quantity, actor.id(), "MANUAL", null, note);
        }
        evaluateAlertState(row, before);
    }

    /** Nhập hoặc xuất kho theo số lượng thay đổi (+ / -) có lưu lịch sử biến động. */
    @Transactional
    public void adjust(AppUserDetails actor, Long branchId, Long variantId, int delta,
                       InventoryTransactionType type, String reason) {
        BranchScope.requireManage(actor, branchId);
        if (delta == 0) {
            throw new BusinessException("Số lượng thay đổi phải khác 0");
        }
        BranchInventory row = inventoryRepository.findByVariantIdAndBranchId(variantId, branchId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy dòng tồn kho"));
        int before = row.getQuantity();
        int after = before + delta;
        if (after < 0) {
            throw new BusinessException("Không đủ tồn kho để xuất (hiện còn " + before + ")");
        }
        row.setQuantity(after);
        recordLedger(row, type, before, delta, after, actor.id(), "MANUAL", null,
                StringUtils.hasText(reason) ? reason.trim() : type.getLabel());
        evaluateAlertState(row, before);
    }

    /** Ghi nhận giao dịch tồn kho từ các nghiệp vụ khác (bán hàng, hủy đơn, điều chuyển, đổi trả). */
    @Transactional
    public void recordSystemMovement(Long branchId, Long variantId, InventoryTransactionType type,
                                     int quantityBefore, int quantityChange, int quantityAfter,
                                     Long actorId, String referenceType, Long referenceId, String reason) {
        if (transactionRepository == null) {
            return;
        }
        BranchInventory row = inventoryRepository.findByVariantIdAndBranchId(variantId, branchId).orElse(null);
        if (row == null) {
            return;
        }
        recordLedger(row, type, quantityBefore, quantityChange, quantityAfter, actorId, referenceType, referenceId, reason);
        evaluateAlertState(row, quantityBefore);
    }

    private void recordLedger(BranchInventory row, InventoryTransactionType type,
                              int before, int change, int after,
                              Long actorId, String refType, Long refId, String reason) {
        if (transactionRepository == null) {
            return;
        }
        InventoryTransaction tx = new InventoryTransaction();
        tx.setCode(newTxCode());
        tx.setBranch(row.getBranch());
        tx.setVariant(row.getVariant());
        tx.setType(type);
        tx.setQuantityBefore(before);
        tx.setQuantityChange(change);
        tx.setQuantityAfter(after);
        if (actorId != null && userRepository != null) {
            tx.setActor(userRepository.getReferenceById(actorId));
        }
        tx.setReferenceType(refType);
        tx.setReferenceId(refId);
        tx.setReason(reason);
        transactionRepository.save(tx);
    }

    /**
     * Cảnh báo tồn kho thấp (chỉ gửi 1 lần khi tụt xuống <= ngưỡng; reset khi nhập vượt ngưỡng).
     * Đồng thời thông báo "Có hàng trở lại" khi tồn tăng từ 0 -> >0 cho khách có sản phẩm trong wishlist.
     */
    private void evaluateAlertState(BranchInventory row, int quantityBefore) {
        if (notificationService == null || row.getBranch() == null || row.getVariant() == null) {
            return;
        }
        int qty = row.getQuantity();
        int threshold = row.getLowStockThreshold();
        if (qty <= threshold) {
            if (!row.isLowStockAlerted()) {
                row.setLowStockAlerted(true);
                String productName = row.getVariant().getProduct().getName();
                String sku = row.getVariant().getSku();
                String branchName = row.getBranch().getName();
                String msg = qty == 0
                        ? "Hết hàng: " + productName + " (" + sku + ") tại " + branchName
                        : "Sắp hết hàng (" + qty + "): " + productName + " (" + sku + ") tại " + branchName;
                String link = "/admin/inventory?branchId=" + row.getBranch().getId() + "&stockFilter=ALERT";
                notificationService.notifyBranchManagers(row.getBranch().getId(), msg, link, NotificationType.LOW_STOCK);
                notificationService.notifyAdmins(msg, link, NotificationType.LOW_STOCK);
            }
        } else if (row.isLowStockAlerted()) {
            row.setLowStockAlerted(false);
        }
        // Sản phẩm có hàng trở lại (0 -> >0): giữ gọn không spam quá nhiều
        if (quantityBefore == 0 && qty > 0 && wishlistRepository != null) {
            Long productId = row.getVariant().getProduct().getId();
            String slug = row.getVariant().getProduct().getSlug();
            String productName = row.getVariant().getProduct().getName();
            wishlistRepository.findAll().stream()
                    .filter(w -> w.getProduct().getId().equals(productId))
                    .map(w -> w.getUser().getId())
                    .distinct()
                    .limit(50)
                    .forEach(uid -> notificationService.notify(uid,
                            "Sản phẩm yêu thích đã có hàng trở lại: " + productName,
                            "/products/" + slug, NotificationType.RESTOCK));
        }
    }

    private String newTxCode() {
        return "ITX" + LocalDate.now().format(DATE_FMT) + String.format("%05d", RANDOM.nextInt(100_000))
                + (char) ('A' + RANDOM.nextInt(26));
    }

    private static String blankToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
