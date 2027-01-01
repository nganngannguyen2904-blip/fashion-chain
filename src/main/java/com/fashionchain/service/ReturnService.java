package com.fashionchain.service;

import com.fashionchain.dto.ReturnForm;
import com.fashionchain.dto.UploadedImage;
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
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Nghiệp vụ đổi trả hàng:
 * - Khách chỉ tạo yêu cầu đổi trả cho đơn COMPLETED của chính mình.
 * - KHÔNG tự động cộng kho khi khách mới gửi yêu cầu!
 * - Chỉ hoàn kho khi nhân viên xác nhận đã nhận hàng thực tế (RECEIVED -> RESTOCKED), có cờ restocked chống cộng lặp.
 */
@Service
public class ReturnService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyMMdd");

    private final ReturnRequestRepository returnRepository;
    private final OrderRepository orderRepository;
    private final BranchInventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final NotificationService notificationService;
    private final ImageService imageService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private WardrobeService wardrobeService;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private LoyaltyService loyaltyService;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ReferralService referralService;

    public ReturnService(ReturnRequestRepository returnRepository, OrderRepository orderRepository,
                         BranchInventoryRepository inventoryRepository, UserRepository userRepository,
                         InventoryService inventoryService, PaymentService paymentService,
                         NotificationService notificationService, ImageService imageService) {
        this.returnRepository = returnRepository;
        this.orderRepository = orderRepository;
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
        this.inventoryService = inventoryService;
        this.paymentService = paymentService;
        this.notificationService = notificationService;
        this.imageService = imageService;
    }

    @Transactional(readOnly = true)
    public List<ReturnRequest> listForCustomer(Long userId) {
        return returnRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    /** Tính số lượng còn có thể đổi/trả cho từng sản phẩm trong đơn (bỏ qua yêu cầu đã bị từ chối). */
    public java.util.Map<Long, Integer> remainingReturnableQty(Order order, List<ReturnRequest> orderReturns) {
        java.util.Map<Long, Integer> requested = new java.util.HashMap<>();
        if (orderReturns != null) {
            for (ReturnRequest rr : orderReturns) {
                if (rr.getStatus() == ReturnStatus.REJECTED) continue;
                for (ReturnItem ri : rr.getItems()) {
                    if (ri.getOrderItem() != null) {
                        requested.merge(ri.getOrderItem().getId(), ri.getQuantity(), Integer::sum);
                    }
                }
            }
        }
        java.util.Map<Long, Integer> result = new java.util.LinkedHashMap<>();
        for (OrderItem it : order.getItems()) {
            int left = it.getQuantity() - requested.getOrDefault(it.getId(), 0);
            if (left > 0) {
                result.put(it.getId(), left);
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Page<ReturnRequest> listForStaff(AppUserDetails actor, Long branchId, ReturnStatus status, Pageable pageable) {
        Long scope = actor.hasRole(Role.ADMIN) ? branchId : actor.branchId();
        return returnRepository.adminSearch(scope, status, pageable);
    }

    @Transactional(readOnly = true)
    public ReturnRequest getForStaff(AppUserDetails actor, Long id) {
        ReturnRequest rr = returnRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu đổi trả"));
        if (!actor.hasRole(Role.ADMIN) && !rr.getBranch().getId().equals(actor.branchId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Yêu cầu đổi trả thuộc chi nhánh khác");
        }
        return rr;
    }

    @Transactional
    public ReturnRequest submit(Long userId, Long orderId, ReturnForm form, MultipartFile proofImage) {
        Order order = orderRepository.findWithItemsById(orderId)
                .filter(o -> o.getUser().getId().equals(userId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));
        if (order.getStatus() != OrderStatus.COMPLETED && order.getStatus() != OrderStatus.DELIVERED) {
            throw new BusinessException("Chỉ có thể gửi yêu cầu đổi trả cho đơn hàng đã giao hoặc đã hoàn tất");
        }
        OrderItem targetItem = order.getItems().stream()
                .filter(i -> i.getId().equals(form.getOrderItemId()))
                .findFirst()
                .orElseThrow(() -> new BusinessException("Sản phẩm không thuộc đơn hàng này"));
        List<ReturnRequest> existing = returnRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(r -> r.getOrder().getId().equals(orderId))
                .toList();
        int remaining = remainingReturnableQty(order, existing).getOrDefault(targetItem.getId(), 0);
        if (remaining <= 0) {
            throw new BusinessException("Sản phẩm này đã được gửi yêu cầu đổi trả trước đó, không thể gửi thêm.");
        }
        if (form.getQuantity() < 1 || form.getQuantity() > remaining) {
            throw new BusinessException("Số lượng còn có thể đổi trả cho sản phẩm này là " + remaining);
        }

        UploadedImage uploaded = (proofImage != null && !proofImage.isEmpty())
                ? imageService.upload(proofImage, "returns") : null;

        ReturnRequest rr = new ReturnRequest();
        rr.setCode(newCode());
        rr.setOrder(order);
        rr.setUser(userRepository.getReferenceById(userId));
        rr.setBranch(order.getBranch());
        rr.setType(form.getType() == null ? ReturnType.RETURN : form.getType());
        rr.setStatus(ReturnStatus.PENDING);
        rr.setReason(form.getReason().trim());
        rr.setDescription(StringUtils.hasText(form.getDescription()) ? form.getDescription().trim() : null);
        if (uploaded != null) {
            rr.setProofImageUrl(uploaded.url());
            rr.setProofImagePublicId(uploaded.publicId());
        }
        BigDecimal refund = targetItem.getUnitPrice().multiply(BigDecimal.valueOf(form.getQuantity()));
        rr.setRefundAmount(refund);

        ReturnItem ri = new ReturnItem();
        ri.setOrderItem(targetItem);
        ri.setQuantity(form.getQuantity());
        rr.addItem(ri);

        returnRepository.save(rr);
        notificationService.notifyBranchStaff(order.getBranch().getId(),
                "Yêu cầu đổi trả mới " + rr.getCode() + " cho đơn " + order.getCode(),
                "/admin/returns/" + rr.getId(), NotificationType.RETURN);
        return rr;
    }

    @Transactional
    public void approve(AppUserDetails actor, Long id, String note) {
        ReturnRequest rr = getForStaff(actor, id);
        if (rr.getStatus() != ReturnStatus.PENDING) {
            throw new BusinessException("Chỉ có thể chấp nhận yêu cầu đang chờ tiếp nhận");
        }
        rr.setStatus(ReturnStatus.APPROVED);
        rr.setHandledBy(userRepository.getReferenceById(actor.id()));
        if (StringUtils.hasText(note)) rr.setAdminNote(note.trim());
        notificationService.notify(rr.getUser().getId(),
                "Yêu cầu đổi trả " + rr.getCode() + " đã được chấp nhận. Vui lòng gửi hàng về chi nhánh.",
                "/orders/" + rr.getOrder().getId(), NotificationType.RETURN);
    }

    @Transactional
    public void reject(AppUserDetails actor, Long id, String note) {
        ReturnRequest rr = getForStaff(actor, id);
        if (rr.getStatus() != ReturnStatus.PENDING) {
            throw new BusinessException("Chỉ có thể từ chối yêu cầu đang chờ tiếp nhận");
        }
        rr.setStatus(ReturnStatus.REJECTED);
        rr.setHandledBy(userRepository.getReferenceById(actor.id()));
        rr.setAdminNote(StringUtils.hasText(note) ? note.trim() : "Không đủ điều kiện đổi trả");
        notificationService.notify(rr.getUser().getId(),
                "Yêu cầu đổi trả " + rr.getCode() + " bị từ chối: " + rr.getAdminNote(),
                "/orders/" + rr.getOrder().getId(), NotificationType.RETURN);
    }

    @Transactional
    public void confirmReceived(AppUserDetails actor, Long id, String note) {
        ReturnRequest rr = getForStaff(actor, id);
        if (rr.getStatus() != ReturnStatus.APPROVED) {
            throw new BusinessException("Chỉ xác nhận nhận hàng cho yêu cầu đã được chấp nhận");
        }
        rr.setStatus(ReturnStatus.RECEIVED);
        rr.setHandledBy(userRepository.getReferenceById(actor.id()));
        if (StringUtils.hasText(note)) rr.setAdminNote(note.trim());
        notificationService.notify(rr.getUser().getId(),
                "Cửa hàng đã nhận được hàng hoàn cho yêu cầu " + rr.getCode(),
                "/orders/" + rr.getOrder().getId(), NotificationType.RETURN);
    }

    /** Hoàn kho chỉ được thực hiện sau khi chi nhánh đã nhận hàng thực tế (RECEIVED). */
    @Transactional
    public void confirmRestock(AppUserDetails actor, Long id) {
        ReturnRequest rr = getForStaff(actor, id);
        if (rr.getStatus() != ReturnStatus.RECEIVED) {
            throw new BusinessException("Chỉ có thể nhập lại kho sau khi đã xác nhận nhận hàng hoàn");
        }
        if (rr.isRestocked()) {
            throw new BusinessException(HttpStatus.CONFLICT, "Hàng của yêu cầu này đã được hoàn kho trước đó");
        }
        Long branchId = rr.getBranch().getId();
        List<ReturnItem> items = List.copyOf(rr.getItems());
        rr.setRestocked(true);
        rr.setStatus(ReturnStatus.RESTOCKED);
        rr.setHandledBy(userRepository.getReferenceById(actor.id()));
        returnRepository.saveAndFlush(rr);

        for (ReturnItem ri : items) {
            ProductVariant v = ri.getOrderItem().getVariant();
            if (v != null) {
                int before = inventoryRepository.findByVariantIdAndBranchId(v.getId(), branchId)
                        .map(BranchInventory::getQuantity).orElse(0);
                inventoryRepository.increaseStock(branchId, v.getId(), ri.getQuantity());
                inventoryService.recordSystemMovement(branchId, v.getId(),
                        InventoryTransactionType.RETURN_RESTOCK, before, ri.getQuantity(), before + ri.getQuantity(),
                        actor.id(), "RETURN", id, "Hoàn kho đổi trả " + rr.getCode());
            }
        }
    }

    @Transactional
    public void confirmRefund(AppUserDetails actor, Long id, String note) {
        ReturnRequest rr = getForStaff(actor, id);
        if (rr.getStatus() != ReturnStatus.RECEIVED && rr.getStatus() != ReturnStatus.RESTOCKED) {
            throw new BusinessException("Chỉ có thể hoàn tiền sau khi đã nhận hàng hoàn");
        }
        rr.setStatus(ReturnStatus.REFUNDED);
        rr.setHandledBy(userRepository.getReferenceById(actor.id()));
        if (StringUtils.hasText(note)) rr.setAdminNote(note.trim());
        paymentService.markOrderRefunded(rr.getOrder(), "Hoàn tiền theo yêu cầu đổi trả " + rr.getCode());
        if (wardrobeService != null) wardrobeService.markReturnedForOrder(rr.getOrder().getId());
        if (loyaltyService != null) loyaltyService.revokeForReturnedOrder(rr.getOrder());
        if (referralService != null) referralService.revokeIfOrderReturned(rr.getOrder());
        notificationService.notify(rr.getUser().getId(),
                "Đã hoàn tiền " + rr.getRefundAmount().toPlainString() + " ₫ cho yêu cầu " + rr.getCode(),
                "/orders/" + rr.getOrder().getId(), NotificationType.RETURN);
    }

    private String newCode() {
        String prefix = "RT" + LocalDate.now().format(DATE_FMT);
        String code;
        do {
            code = prefix + String.format("%04d", RANDOM.nextInt(10_000));
        } while (returnRepository.existsByCode(code));
        return code;
    }
}
