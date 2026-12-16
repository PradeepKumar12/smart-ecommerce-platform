package com.pradeep.ecommerce.payment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByOrder_IdAndIdempotencyKey(Long orderId, String idempotencyKey);

    Optional<Payment> findFirstByOrder_IdOrderByIdDesc(Long orderId);

    boolean existsByOrder_IdAndStatus(Long orderId, PaymentStatus status);

    List<Payment> findByOrder_IdAndStatusAndOperation(
            Long orderId, PaymentStatus status, PaymentOperation operation);

    @org.springframework.data.jpa.repository.Query(
            "select distinct p from Payment p join p.order o join o.items oi "
                    + "where oi.sellerId = :sellerId "
                    + "and p.status = com.pradeep.ecommerce.payment.PaymentStatus.REFUNDED "
                    + "and p.operation = com.pradeep.ecommerce.payment.PaymentOperation.REFUND "
                    + "order by p.id asc")
    List<Payment> findRefundPaymentsForSeller(
            @org.springframework.data.repository.query.Param("sellerId") Long sellerId);
}
