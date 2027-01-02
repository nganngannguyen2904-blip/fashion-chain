package com.fashionchain.service;

import com.fashionchain.dto.TransferForm;
import com.fashionchain.entity.*;
import com.fashionchain.entity.enums.InventoryTransactionType;
import com.fashionchain.entity.enums.NotificationType;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.entity.enums.TransferStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.*;
import com.fashionchain.security.AppUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Nghiệp vụ điều chuyển hàng giữa các chi nhánh:
 * DRAFT -> PENDING -> APPROVED -> IN_TRANSIT (trừ kho nguồn) -> RECEIVED (cộng kho đích).
 * Sử dụng transitionStatus nguyên tử chống cộng/trừ kho lặp khi có 2 request đồng thời.
 */
@Service
public class StockTransferService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyMMdd");

    private final StockTransferRepository transferRepository;
    private final StoreBranchRepository branchRepository;
    private final ProductVariantRepository variantRepository;
    private final BranchInventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final InventoryService inventoryService;
    private final NotificationService notificationService;

    public StockTransferService(StockTransferRepository transferRepository, StoreBranchRepository branchRepository,
                                ProductVariantRepository variantRepository, BranchInventoryRepository inventoryRepository,
                                UserRepository userRepository, InventoryService inventoryService,
                                NotificationService notificationService) {
        this.transferRepository = transferRepository;
        this.branchRepository = branchRepository;
        this.variantRepository = variantRepository;
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
        this.inventoryService = inventoryService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public Page<StockTransfer> list(AppUserDetails actor, Long branchId, TransferStatus status, Pageable pageable) {
        Long scope = actor.hasRole(Role.ADMIN) ? branchId : actor.branchId();
        return transferRepository.search(scope, status, pageable);
    }

    @Transactional(readOnly = true)
    public StockTransfer getDetail(AppUserDetails actor, Long id) {
        StockTransfer st = transferRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy phiếu điều chuyển"));
        if (!actor.hasRole(Role.ADMIN)) {
            Long myBranch = actor.branchId();
            if (!st.getSourceBranch().getId().equals(myBranch) && !st.getTargetBranch().getId().equals(myBranch)) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Phiếu điều chuyển không thuộc chi nhánh của bạn");
            }
        }
        return st;
    }

    @Transactional
    public StockTransfer create(AppUserDetails actor, TransferForm form) {
        Long sourceId = actor.hasRole(Role.ADMIN) ? form.getSourceBranchId() : actor.branchId();
        Long targetId = form.getTargetBranchId();
        if (sourceId == null || targetId == null) {
            throw new BusinessException("Vui lòng chọn đầy đủ chi nhánh nguồn và chi nhánh đích");
        }
        if (sourceId.equals(targetId)) {
            throw new BusinessException("Chi nhánh nguồn và chi nhánh đích không được trùng nhau");
        }
        StoreBranch source = branchRepository.findById(sourceId)
                .filter(StoreBranch::isActive)
                .orElseThrow(() -> new BusinessException("Chi nhánh nguồn không tồn tại hoặc đang tạm ngưng"));
        StoreBranch target = branchRepository.findById(targetId)
                .filter(StoreBranch::isActive)
                .orElseThrow(() -> new BusinessException("Chi nhánh đích không tồn tại hoặc đang tạm ngưng"));
        ProductVariant variant = variantRepository.findById(form.getVariantId())
                .orElseThrow(() -> new BusinessException("Biến thể sản phẩm không tồn tại"));

        BranchInventory srcInv = inventoryRepository.findByVariantIdAndBranchId(variant.getId(), source.getId())
                .orElseThrow(() -> new BusinessException("Không tìm thấy dữ liệu tồn kho tại chi nhánh nguồn"));
        if (srcInv.getAvailableQuantity() < form.getQuantity()) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "Tồn kho khả dụng tại " + source.getName() + " chỉ còn " + srcInv.getAvailableQuantity());
        }

        StockTransfer transfer = new StockTransfer();
        transfer.setCode(newCode());
        transfer.setSourceBranch(source);
        transfer.setTargetBranch(target);
        transfer.setStatus(form.isDraft() ? TransferStatus.DRAFT : TransferStatus.PENDING);
        transfer.setCreatedBy(userRepository.getReferenceById(actor.id()));
        transfer.setNote(StringUtils.hasText(form.getNote()) ? form.getNote().trim() : null);

        StockTransferItem item = new StockTransferItem();
        item.setVariant(variant);
        item.setQuantity(form.getQuantity());
        transfer.addItem(item);

        transfer = transferRepository.saveAndFlush(transfer);
        if (transfer.getStatus() == TransferStatus.PENDING) {
            notificationService.notifyAdmins("Phiếu điều chuyển mới " + transfer.getCode() + " (" + source.getName()
                    + " → " + target.getName() + ")", "/admin/transfers/" + transfer.getId(), NotificationType.TRANSFER);
        }
        return transfer;
    }

    @Transactional
    public void submit(AppUserDetails actor, Long id) {
        StockTransfer st = getDetail(actor, id);
        requireSourceOrAdmin(actor, st);
        if (transferRepository.transitionStatus(id, TransferStatus.DRAFT, TransferStatus.PENDING) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "Chỉ có thể gửi duyệt phiếu ở trạng thái Bản nháp");
        }
        notificationService.notifyAdmins("Phiếu điều chuyển " + st.getCode() + " chờ duyệt",
                "/admin/transfers/" + id, NotificationType.TRANSFER);
    }

    @Transactional
    public void approve(AppUserDetails actor, Long id) {
        StockTransfer st = getDetail(actor, id);
        if (!actor.hasRole(Role.ADMIN)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Chỉ Quản trị viên (ADMIN) mới có quyền duyệt phiếu điều chuyển");
        }
        if (transferRepository.transitionStatus(id, TransferStatus.PENDING, TransferStatus.APPROVED) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "Phiếu không còn ở trạng thái Chờ duyệt");
        }
        StockTransfer refreshed = transferRepository.findById(id).orElseThrow();
        refreshed.setApprovedBy(userRepository.getReferenceById(actor.id()));
        notificationService.notifyBranchManagers(st.getSourceBranch().getId(),
                "Phiếu điều chuyển " + st.getCode() + " đã được duyệt, sẵn sàng xuất kho",
                "/admin/transfers/" + id, NotificationType.TRANSFER);
    }

    @Transactional
    public void reject(AppUserDetails actor, Long id, String reason) {
        StockTransfer st = getDetail(actor, id);
        if (!actor.hasRole(Role.ADMIN)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Chỉ Quản trị viên (ADMIN) mới có quyền từ chối phiếu");
        }
        if (transferRepository.transitionStatus(id, TransferStatus.PENDING, TransferStatus.REJECTED) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "Phiếu không ở trạng thái Chờ duyệt");
        }
        StockTransfer refreshed = transferRepository.findById(id).orElseThrow();
        refreshed.setApprovedBy(userRepository.getReferenceById(actor.id()));
        if (StringUtils.hasText(reason)) {
            refreshed.setDiscrepancyNote(reason.trim());
        }
        notificationService.notifyBranchManagers(st.getSourceBranch().getId(),
                "Phiếu điều chuyển " + st.getCode() + " bị từ chối",
                "/admin/transfers/" + id, NotificationType.TRANSFER);
    }

    @Transactional
    public void cancel(AppUserDetails actor, Long id) {
        StockTransfer st = getDetail(actor, id);
        requireSourceOrAdmin(actor, st);
        TransferStatus current = st.getStatus();
        if (!current.canMoveTo(TransferStatus.CANCELLED)) {
            throw new BusinessException(HttpStatus.CONFLICT, "Không thể hủy phiếu ở trạng thái " + current.getLabel());
        }
        if (transferRepository.transitionStatus(id, current, TransferStatus.CANCELLED) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "Trạng thái phiếu đã thay đổi, vui lòng thử lại");
        }
    }

    /** Bước xuất kho: chuyển APPROVED -> IN_TRANSIT nguyên tử và trừ tồn kho chi nhánh nguồn. */
    @Transactional
    public void dispatch(AppUserDetails actor, Long id) {
        StockTransfer st = getDetail(actor, id);
        requireSourceOrAdmin(actor, st);
        if (transferRepository.transitionStatus(id, TransferStatus.APPROVED, TransferStatus.IN_TRANSIT) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "Phiếu chưa được duyệt hoặc đã xuất kho");
        }
        Long srcId = st.getSourceBranch().getId();
        for (StockTransferItem item : st.getItems()) {
            BranchInventory inv = inventoryRepository.findByVariantIdAndBranchId(item.getVariant().getId(), srcId)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy tồn kho nguồn"));
            int before = inv.getQuantity();
            if (inventoryRepository.decreaseStock(srcId, item.getVariant().getId(), item.getQuantity()) == 0) {
                throw new BusinessException(HttpStatus.CONFLICT,
                        "Không đủ tồn kho nguồn cho " + item.getVariant().getSku() + " (cần " + item.getQuantity() + ")");
            }
            inventoryService.recordSystemMovement(srcId, item.getVariant().getId(),
                    InventoryTransactionType.TRANSFER_OUT, before, -item.getQuantity(), before - item.getQuantity(),
                    actor.id(), "TRANSFER", id, "Xuất điều chuyển " + st.getCode() + " sang " + st.getTargetBranch().getName());
        }
        StockTransfer refreshed = transferRepository.findById(id).orElseThrow();
        refreshed.setDispatchedBy(userRepository.getReferenceById(actor.id()));
        refreshed.setDispatchedAt(LocalDateTime.now());

        notificationService.notifyBranchManagers(st.getTargetBranch().getId(),
                "Hàng điều chuyển " + st.getCode() + " từ " + st.getSourceBranch().getName() + " đang trên đường đến",
                "/admin/transfers/" + id, NotificationType.TRANSFER);
    }

    /**
     * Bước nhận hàng: chuyển IN_TRANSIT -> RECEIVED nguyên tử (chống cộng kho 2 lần khi gửi lặp)
     * và cộng tồn kho tại chi nhánh đích theo số lượng thực nhận.
     */
    @Transactional
    public void receive(AppUserDetails actor, Long id, Map<Long, Integer> receivedQtyByItemId, String discrepancyNote) {
        StockTransfer st = getDetail(actor, id);
        requireTargetOrAdmin(actor, st);
        if (transferRepository.transitionStatus(id, TransferStatus.IN_TRANSIT, TransferStatus.RECEIVED) == 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "Phiếu không ở trạng thái Đang vận chuyển hoặc đã được nhận trước đó");
        }
        Long targetId = st.getTargetBranch().getId();
        StockTransfer managed = transferRepository.findDetailById(id).orElseThrow();
        boolean hasDiscrepancy = false;

        for (StockTransferItem item : managed.getItems()) {
            int actualQty = receivedQtyByItemId != null && receivedQtyByItemId.containsKey(item.getId())
                    ? receivedQtyByItemId.get(item.getId())
                    : item.getQuantity();
            if (actualQty < 0 || actualQty > item.getQuantity()) {
                throw new BusinessException("Số lượng thực nhận phải từ 0 đến " + item.getQuantity());
            }
            if (actualQty != item.getQuantity()) {
                hasDiscrepancy = true;
            }
            item.setReceivedQuantity(actualQty);
            if (actualQty > 0) {
                BranchInventory targetInv = inventoryRepository.findByVariantIdAndBranchId(item.getVariant().getId(), targetId)
                        .orElseThrow(() -> new BusinessException("Không tìm thấy tồn kho chi nhánh đích"));
                int before = targetInv.getQuantity();
                inventoryRepository.increaseStock(targetId, item.getVariant().getId(), actualQty);
                inventoryService.recordSystemMovement(targetId, item.getVariant().getId(),
                        InventoryTransactionType.TRANSFER_IN, before, actualQty, before + actualQty,
                        actor.id(), "TRANSFER", id, "Nhận điều chuyển " + st.getCode() + " từ " + st.getSourceBranch().getName());
            }
        }
        // Reload sau modifying query clearAutomatically
        StockTransfer finalTransfer = transferRepository.findDetailById(id).orElseThrow();
        for (StockTransferItem item : finalTransfer.getItems()) {
            int actualQty = receivedQtyByItemId != null && receivedQtyByItemId.containsKey(item.getId())
                    ? receivedQtyByItemId.get(item.getId())
                    : item.getQuantity();
            item.setReceivedQuantity(actualQty);
        }
        finalTransfer.setReceivedBy(userRepository.getReferenceById(actor.id()));
        finalTransfer.setReceivedAt(LocalDateTime.now());
        if (StringUtils.hasText(discrepancyNote)) {
            finalTransfer.setDiscrepancyNote(discrepancyNote.trim());
        } else if (hasDiscrepancy) {
            finalTransfer.setDiscrepancyNote("Nhận chênh lệch số lượng so với phiếu xuất");
        }
        notificationService.notifyBranchManagers(st.getSourceBranch().getId(),
                "Chi nhánh " + st.getTargetBranch().getName() + " đã nhận phiếu " + st.getCode(),
                "/admin/transfers/" + id, NotificationType.TRANSFER);
    }

    private static void requireSourceOrAdmin(AppUserDetails actor, StockTransfer st) {
        if (!actor.hasRole(Role.ADMIN) && !st.getSourceBranch().getId().equals(actor.branchId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Chỉ chi nhánh nguồn hoặc ADMIN mới có quyền thao tác bước này");
        }
    }

    private static void requireTargetOrAdmin(AppUserDetails actor, StockTransfer st) {
        if (!actor.hasRole(Role.ADMIN) && !st.getTargetBranch().getId().equals(actor.branchId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Chỉ chi nhánh đích hoặc ADMIN mới có quyền xác nhận nhận hàng");
        }
    }

    private String newCode() {
        String prefix = "TF" + LocalDate.now().format(DATE_FMT);
        String code;
        do {
            code = prefix + String.format("%04d", RANDOM.nextInt(10_000));
        } while (transferRepository.existsByCode(code));
        return code;
    }
}
