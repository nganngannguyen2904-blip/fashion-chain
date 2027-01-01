package com.fashionchain.repository;

import com.fashionchain.entity.Payment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @EntityGraph(attributePaths = {"order", "order.branch", "order.user"})
    Optional<Payment> findByTransactionRef(String transactionRef);

    List<Payment> findByOrderIdOrderByCreatedAtDesc(Long orderId);
}
