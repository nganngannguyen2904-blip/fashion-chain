package com.fashionchain.service;

import com.fashionchain.dto.NotificationView;
import com.fashionchain.entity.Notification;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.NotificationType;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.NotificationRepository;
import com.fashionchain.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

/** Lưu thông báo vào DB và đẩy real-time tới /user/queue/notifications của người nhận. */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messaging;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository,
                               SimpMessagingTemplate messaging) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.messaging = messaging;
    }

    @Transactional
    public void notify(Long userId, String message, String link) {
        notify(userId, message, link, NotificationType.SYSTEM);
    }

    @Transactional
    public void notify(Long userId, String message, String link, NotificationType type) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
        send(user, message, link, type);
    }

    /** Báo cho nhân viên và quản lý đang hoạt động của một chi nhánh. */
    @Transactional
    public void notifyBranchStaff(Long branchId, String message, String link) {
        notifyBranchStaff(branchId, message, link, NotificationType.ORDER);
    }

    @Transactional
    public void notifyBranchStaff(Long branchId, String message, String link, NotificationType type) {
        userRepository.findByBranchIdAndRoleInAndEnabledTrue(branchId, List.of(Role.STAFF, Role.BRANCH_MANAGER))
                .forEach(u -> send(u, message, link, type));
        userRepository.findByRoleAndEnabledTrue(Role.ADMIN)
                .forEach(u -> send(u, message, link, type));
    }

    /** Báo cho quản lý chi nhánh (ví dụ cảnh báo tồn kho thấp, phiếu điều chuyển). */
    @Transactional
    public void notifyBranchManagers(Long branchId, String message, String link, NotificationType type) {
        userRepository.findByBranchIdAndRoleInAndEnabledTrue(branchId, List.of(Role.BRANCH_MANAGER))
                .forEach(u -> send(u, message, link, type));
    }

    /** Báo cho tất cả ADMIN đang hoạt động. */
    @Transactional
    public void notifyAdmins(String message, String link, NotificationType type) {
        userRepository.findByRoleAndEnabledTrue(Role.ADMIN)
                .forEach(u -> send(u, message, link, type));
    }

    /** Báo cho tất cả nhân viên hỗ trợ (ADMIN, quản lý chi nhánh, nhân viên) đang hoạt động. */
    @Transactional
    public void notifySupportStaff(String message, String link, NotificationType type) {
        userRepository.findByRoleInAndEnabledTrue(List.of(Role.ADMIN, Role.BRANCH_MANAGER, Role.STAFF))
                .forEach(u -> send(u, message, link, type));
    }

    @Transactional(readOnly = true)
    public NotificationView.Inbox inbox(Long userId) {
        return new NotificationView.Inbox(notificationRepository.countByUserIdAndReadFalse(userId),
                notificationRepository.findTop20ByUserIdOrderByCreatedAtDescIdDesc(userId).stream()
                        .map(NotificationView::of).toList());
    }

    @Transactional(readOnly = true)
    public Page<Notification> history(Long userId, Pageable pageable) {
        return notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);
    }

    @Transactional
    public void markAllRead(Long userId) {
        notificationRepository.markAllRead(userId);
    }

    @Transactional
    public void markOneRead(Long userId, Long notificationId) {
        notificationRepository.markOneRead(notificationId, userId);
    }

    private void send(User user, String message, String link, NotificationType type) {
        Notification n = new Notification();
        n.setUser(user);
        n.setMessage(message);
        n.setLink(link);
        n.setType(type == null ? NotificationType.SYSTEM : type);
        NotificationView view = NotificationView.of(notificationRepository.save(n));
        String email = user.getEmail();
        // Chỉ đẩy khi transaction commit: đơn hàng bị rollback thì không có thông báo "ma".
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    messaging.convertAndSendToUser(email, "/queue/notifications", view);
                }
            });
        } else {
            messaging.convertAndSendToUser(email, "/queue/notifications", view);
        }
    }
}
