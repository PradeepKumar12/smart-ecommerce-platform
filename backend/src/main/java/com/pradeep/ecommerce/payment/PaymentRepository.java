package com.pradeep.ecommerce.payment;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByOrder_IdAndIdempotencyKey(Long orderId, String idempotencyKey);

    Optional<Payment> findFirstByOrder_IdOrderByIdDesc(Long orderId);
}
