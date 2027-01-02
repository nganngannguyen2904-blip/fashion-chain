package com.fashionchain.repository;

import com.fashionchain.entity.StylistAppointment;
import com.fashionchain.entity.enums.StylistAppointmentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StylistAppointmentRepository extends JpaRepository<StylistAppointment, Long> {

    boolean existsByBranchIdAndAppointmentDateAndTimeSlotAndStatusIn(
            Long branchId, LocalDate appointmentDate, String timeSlot, Collection<StylistAppointmentStatus> statuses);

    @EntityGraph(attributePaths = {"branch", "staff", "product"})
    List<StylistAppointment> findByUserIdOrderByAppointmentDateDescIdDesc(Long userId);

    @EntityGraph(attributePaths = {"user", "branch", "staff", "product"})
    List<StylistAppointment> findAllByOrderByAppointmentDateDescIdDesc();

    @EntityGraph(attributePaths = {"user", "branch", "staff", "product"})
    List<StylistAppointment> findByBranchIdOrderByAppointmentDateDescIdDesc(Long branchId);

    @EntityGraph(attributePaths = {"user", "branch", "staff", "product"})
    Optional<StylistAppointment> findWithDetailsById(Long id);
}
