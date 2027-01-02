package com.fashionchain.service;

import com.fashionchain.entity.Product;
import com.fashionchain.entity.StoreBranch;
import com.fashionchain.entity.StylistAppointment;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.NotificationType;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.entity.enums.StylistAppointmentStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.repository.StoreBranchRepository;
import com.fashionchain.repository.StylistAppointmentRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.security.AppUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class StylistService {

    public static final List<String> ALLOWED_SLOTS = List.of(
            "09:30", "11:00", "14:00", "15:30", "17:00", "19:00"
    );

    public static final List<String> TOPICS = List.of(
            "Tư vấn phối đồ đi làm",
            "Tư vấn phong cách hàng ngày",
            "Tư vấn trang phục dự sự kiện",
            "Tư vấn bộ sưu tập mới",
            "Tư vấn chọn màu và size"
    );

    private static final Set<StylistAppointmentStatus> ACTIVE_BOOKING_STATUSES = Set.of(
            StylistAppointmentStatus.PENDING, StylistAppointmentStatus.CONFIRMED
    );

    private final StylistAppointmentRepository appointmentRepository;
    private final StoreBranchRepository branchRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final NotificationService notificationService;

    public StylistService(StylistAppointmentRepository appointmentRepository,
                          StoreBranchRepository branchRepository,
                          UserRepository userRepository,
                          ProductRepository productRepository,
                          NotificationService notificationService) {
        this.appointmentRepository = appointmentRepository;
        this.branchRepository = branchRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public StylistAppointment book(Long userId, Long branchId, LocalDate date, String timeSlot,
                                   String topic, Long productId, String notes) {
        if (date == null || date.isBefore(LocalDate.now())) {
            throw new BusinessException("Ngày hẹn phải từ hôm nay trở đi");
        }
        if (!StringUtils.hasText(timeSlot) || !ALLOWED_SLOTS.contains(timeSlot.trim())) {
            throw new BusinessException("Khung giờ không hợp lệ hoặc ngoài giờ hoạt động (" + String.join(", ", ALLOWED_SLOTS) + ")");
        }
        if (!StringUtils.hasText(topic)) {
            throw new BusinessException("Vui lòng chọn chủ đề tư vấn");
        }
        StoreBranch branch = branchRepository.findById(branchId)
                .filter(StoreBranch::isActive)
                .orElseThrow(() -> new BusinessException("Chi nhánh không tồn tại hoặc đang ngừng hoạt động"));

        // Kiểm tra trùng lịch trong cùng chi nhánh + ngày + khung giờ
        boolean occupied = appointmentRepository.existsByBranchIdAndAppointmentDateAndTimeSlotAndStatusIn(
                branch.getId(), date, timeSlot.trim(), ACTIVE_BOOKING_STATUSES);
        if (occupied) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "Khung giờ " + timeSlot + " ngày " + date + " tại " + branch.getName() + " đã có khách đặt. Vui lòng chọn khung giờ khác.");
        }

        User customer = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản"));

        StylistAppointment appt = new StylistAppointment();
        appt.setCode("ST" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"))
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
        appt.setUser(customer);
        appt.setBranch(branch);
        appt.setAppointmentDate(date);
        appt.setTimeSlot(timeSlot.trim());
        appt.setTopic(topic.trim());
        appt.setNotes(StringUtils.hasText(notes) ? notes.trim() : null);
        if (productId != null) {
            Product p = productRepository.findById(productId).filter(Product::isActive).orElse(null);
            appt.setProduct(p);
        }
        appt.setStatus(StylistAppointmentStatus.PENDING);

        StylistAppointment saved = appointmentRepository.save(appt);
        notificationService.notifyBranchStaff(branch.getId(),
                "Lịch hẹn Stylist mới " + saved.getCode() + " (" + date + " " + timeSlot + ")",
                "/admin/stylist", NotificationType.SYSTEM);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<StylistAppointment> listForCustomer(Long userId) {
        return appointmentRepository.findByUserIdOrderByAppointmentDateDescIdDesc(userId);
    }

    @Transactional
    public void cancelByCustomer(Long userId, Long appointmentId) {
        StylistAppointment appt = appointmentRepository.findWithDetailsById(appointmentId)
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy lịch hẹn"));
        if (appt.getStatus() == StylistAppointmentStatus.COMPLETED || appt.getStatus() == StylistAppointmentStatus.CANCELLED) {
            throw new BusinessException("Lịch hẹn này không thể hủy");
        }
        appt.setStatus(StylistAppointmentStatus.CANCELLED);
        appointmentRepository.save(appt);
    }

    @Transactional(readOnly = true)
    public List<StylistAppointment> listForStaff(AppUserDetails actor, Long branchFilter) {
        if (actor.hasRole(Role.ADMIN)) {
            return branchFilter != null
                    ? appointmentRepository.findByBranchIdOrderByAppointmentDateDescIdDesc(branchFilter)
                    : appointmentRepository.findAllByOrderByAppointmentDateDescIdDesc();
        }
        if (actor.branchId() == null) {
            return List.of();
        }
        return appointmentRepository.findByBranchIdOrderByAppointmentDateDescIdDesc(actor.branchId());
    }

    @Transactional
    public StylistAppointment updateStatusByStaff(AppUserDetails actor, Long appointmentId,
                                                  StylistAppointmentStatus newStatus, String staffNotes) {
        StylistAppointment appt = appointmentRepository.findWithDetailsById(appointmentId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy lịch hẹn"));
        if (!actor.hasRole(Role.ADMIN) && (actor.branchId() == null || !actor.branchId().equals(appt.getBranch().getId()))) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn chỉ được xử lý lịch hẹn thuộc chi nhánh mình");
        }
        appt.setStatus(newStatus);
        if (StringUtils.hasText(staffNotes)) {
            appt.setStaffNotes(staffNotes.trim());
        }
        userRepository.findById(actor.id()).ifPresent(appt::setStaff);
        StylistAppointment saved = appointmentRepository.save(appt);

        notificationService.notify(appt.getUser().getId(),
                "Lịch hẹn Stylist " + appt.getCode() + " đã chuyển sang: " + newStatus.getLabel(),
                "/stylist", NotificationType.SYSTEM);
        return saved;
    }
}
