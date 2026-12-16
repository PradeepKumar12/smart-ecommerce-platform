package com.pradeep.ecommerce.payment;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByOrder_IdAndIdempotencyKey(Long orderId, String idempotencyKey);

    Optional<Payment> findFirstByOrder_IdOrderByIdDesc(Long orderId);

    boolean existsByOrder_IdAndStatus(Long orderId, PaymentStatus status);

    List<Payment> findByOrder_IdAndStatusAndOperation(
            Long orderId, PaymentStatus status, PaymentOperation operation);

    @Query("select p.id as paymentId, p.idempotencyKey as idempotencyKey, "
            + "p.amount as amount, o.totalAmount as orderTotal, oi.sellerId as sellerId, "
            + "sum(oi.subtotal) as sellerSubtotal "
            + "from Payment p join p.order o left join o.items oi "
            + "where oi.sellerId = :sellerId "
            + "and p.status = com.pradeep.ecommerce.payment.PaymentStatus.REFUNDED "
            + "and p.operation = com.pradeep.ecommerce.payment.PaymentOperation.REFUND "
            + "group by p.id, p.idempotencyKey, p.amount, o.id, o.totalAmount, oi.sellerId "
            + "order by p.id asc")
    List<PaymentRefundAllocationProjection> findRefundAllocationsForSeller(
            @Param("sellerId") Long sellerId);

    @Query("select p.id as paymentId, p.idempotencyKey as idempotencyKey, "
            + "p.amount as amount, o.totalAmount as orderTotal, oi.sellerId as sellerId, "
            + "sum(oi.subtotal) as sellerSubtotal "
            + "from Payment p join p.order o left join o.items oi "
            + "where p.status = com.pradeep.ecommerce.payment.PaymentStatus.REFUNDED "
            + "and p.operation = com.pradeep.ecommerce.payment.PaymentOperation.REFUND "
            + "group by p.id, p.idempotencyKey, p.amount, o.id, o.totalAmount, oi.sellerId "
            + "order by p.id asc")
    List<PaymentRefundAllocationProjection> findRefundAllocations();

    @Query("select p from Payment p "
            + "where (:status is null or p.status = :status) "
            + "and (:operation is null or p.operation = :operation) "
            + "and (:from is null or p.createdAt >= :from) "
            + "and (:to is null or p.createdAt <= :to)")
    Page<Payment> findAdminPayments(@Param("status") PaymentStatus status,
                                    @Param("operation") PaymentOperation operation,
                                    @Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to,
                                    Pageable pageable);
}
