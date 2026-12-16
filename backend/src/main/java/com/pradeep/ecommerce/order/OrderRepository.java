package com.pradeep.ecommerce.order;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import javax.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = "items")
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = "items")
    Optional<Order> findByIdAndUserId(Long orderId, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :orderId")
    Optional<Order> findByIdForUpdate(@Param("orderId") Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :orderId and o.user.id = :userId")
    Optional<Order> findByIdAndUserIdForUpdate(
            @Param("orderId") Long orderId,
            @Param("userId") Long userId);

    @EntityGraph(attributePaths = "items")
    @Query("select distinct o from Order o join o.items oi "
            + "where oi.sellerId = :sellerId order by o.createdAt desc")
    List<Order> findSellerOrders(@Param("sellerId") Long sellerId);

    @EntityGraph(attributePaths = "items")
    @Query("select o from Order o join o.items oi "
            + "where o.id = :orderId and oi.sellerId = :sellerId")
    Optional<Order> findSellerOrder(@Param("orderId") Long orderId,
                                    @Param("sellerId") Long sellerId);

    @Query("select o.id as orderId, o.createdAt as createdAt, oi.sellerId as sellerId, "
            + "sum(oi.subtotal) as grossSales, sum(oi.quantity) as soldQuantity "
            + "from Order o join o.items oi "
            + "where oi.sellerId = :sellerId and o.status <> "
            + "com.pradeep.ecommerce.order.OrderStatus.CANCELLED "
            + "and exists (select p.id from Payment p where p.order = o "
            + "and p.status = com.pradeep.ecommerce.payment.PaymentStatus.SUCCESS) "
            + "group by o.id, o.createdAt, oi.sellerId")
    List<OrderSalesProjection> findSellerSales(@Param("sellerId") Long sellerId);

    @Query("select o.id as orderId, o.createdAt as createdAt, oi.sellerId as sellerId, "
            + "sum(oi.subtotal) as grossSales, sum(oi.quantity) as soldQuantity "
            + "from Order o join o.items oi "
            + "where o.status <> com.pradeep.ecommerce.order.OrderStatus.CANCELLED "
            + "and exists (select p.id from Payment p where p.order = o "
            + "and p.status = com.pradeep.ecommerce.payment.PaymentStatus.SUCCESS) "
            + "group by o.id, o.createdAt, oi.sellerId")
    List<OrderSalesProjection> findPlatformSales();

    @EntityGraph(attributePaths = "items")
    @Query("select o from Order o "
            + "where (:status is null or o.status = :status) "
            + "and (:from is null or o.createdAt >= :from) "
            + "and (:to is null or o.createdAt <= :to)")
    Page<Order> findAdminOrders(@Param("status") OrderStatus status,
                                @Param("from") LocalDateTime from,
                                @Param("to") LocalDateTime to,
                                Pageable pageable);
}
