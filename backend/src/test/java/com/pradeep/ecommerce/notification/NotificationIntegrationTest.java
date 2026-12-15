package com.pradeep.ecommerce.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import com.pradeep.ecommerce.cart.CartRequest;
import com.pradeep.ecommerce.cart.CartService;
import com.pradeep.ecommerce.order.Order;
import com.pradeep.ecommerce.order.OrderItem;
import com.pradeep.ecommerce.order.OrderRepository;
import com.pradeep.ecommerce.order.OrderResponse;
import com.pradeep.ecommerce.order.OrderService;
import com.pradeep.ecommerce.order.OrderStatus;
import com.pradeep.ecommerce.order.OrderStatusRequest;
import com.pradeep.ecommerce.payment.PaymentRepository;
import com.pradeep.ecommerce.payment.PaymentRequest;
import com.pradeep.ecommerce.payment.PaymentService;
import com.pradeep.ecommerce.payment.PaymentStatus;
import com.pradeep.ecommerce.payment.RefundRequest;
import com.pradeep.ecommerce.payment.SimulationMode;
import com.pradeep.ecommerce.product.Product;
import com.pradeep.ecommerce.product.ProductRepository;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import com.pradeep.ecommerce.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
class NotificationIntegrationTest {

    @Autowired private ApplicationEventPublisher publisher;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private UserRepository users;
    @Autowired private ProductRepository products;
    @Autowired private OrderRepository orders;
    @Autowired private OrderService orderService;
    @Autowired private CartService cartService;
    @Autowired private PaymentRepository payments;
    @Autowired private PaymentService paymentService;
    @SpyBean private NotificationRepository notifications;

    private User buyer;
    private User admin;
    private Order order;
    private Product product;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        buyer = users.save(new User("Buyer", "Test", "buyer-" + suffix + "@example.com",
                UUID.randomUUID().toString(), UserRole.CUSTOMER));
        admin = users.save(new User("Admin", "Test", "admin-" + suffix + "@example.com",
                UUID.randomUUID().toString(), UserRole.ADMIN));
        product = products.save(new Product("Product " + suffix, "Test", new BigDecimal("12.50"), 2));
        order = new Order(buyer);
        order.addItem(new OrderItem(product, 2));
        order = orders.saveAndFlush(Objects.requireNonNull(order));
    }

    @Test
    void committedEventsPersistAllRequestedNotificationTypes() {
        new TransactionTemplate(Objects.requireNonNull(transactionManager)).executeWithoutResult(transaction -> {
            publisher.publishEvent(new OrderConfirmationEvent(order.getId(), buyer.getEmail(), new BigDecimal("25.00")));
            publisher.publishEvent(new OrderStatusChangedEvent(
                    order.getId(), buyer.getEmail(), OrderStatus.PENDING, OrderStatus.CONFIRMED));
            publisher.publishEvent(new PaymentSuccessEvent(order.getId(), buyer.getEmail(), new BigDecimal("25.00")));
            publisher.publishEvent(new PaymentRefundedEvent(order.getId(), buyer.getEmail(), new BigDecimal("25.00")));
        });

        List<Notification> records = forBuyer();
        assertEquals(4, records.size());
        assertEquals(1, count(records, NotificationType.ORDER_CONFIRMATION));
        assertEquals(1, count(records, NotificationType.ORDER_STATUS_CHANGED));
        assertEquals(1, count(records, NotificationType.PAYMENT_SUCCESS));
        assertEquals(1, count(records, NotificationType.PAYMENT_REFUNDED));
        for (Notification notification : records) {
            assertNotNull(notification.getId());
            assertNotNull(notification.getCreatedAt());
            assertFalse(notification.getSubject().isBlank());
            assertTrue(notification.getBody().contains(order.getId().toString()));
            assertFalse(notification.getBody().contains(buyer.getPassword()));
        }
    }

    @Test
    void checkoutAndAdminStatusUpdateNotifyTheOrderOwner() {
        CartRequest cartRequest = new CartRequest();
        cartRequest.setProductId(product.getId());
        cartRequest.setQuantity(1);
        cartService.add(() -> buyer.getEmail(), cartRequest);
        OrderResponse placed = orderService.checkout(() -> buyer.getEmail());
        OrderStatusRequest status = new OrderStatusRequest();
        status.setStatus(OrderStatus.CONFIRMED);
        orderService.updateStatus(() -> admin.getEmail(), placed.getId(), status, true);

        List<Notification> records = forBuyer();
        assertEquals(2, records.size());
        assertEquals(1, count(records, NotificationType.ORDER_CONFIRMATION));
        assertEquals(1, count(records, NotificationType.ORDER_STATUS_CHANGED));
        assertTrue(records.stream().allMatch(notification -> notification.getBody().contains(placed.getId().toString())));
        assertFalse(notifications.findAll().stream()
                .anyMatch(notification -> notification.getRecipient().equals(admin.getEmail())));
    }

    @Test
    void rollbackDoesNotStoreNotificationsOrBusinessChanges() {
        new TransactionTemplate(Objects.requireNonNull(transactionManager)).executeWithoutResult(transaction -> {
            paymentService.initiate(() -> buyer.getEmail(), paymentRequest("rollback"));
            transaction.setRollbackOnly();
        });
        assertTrue(forBuyer().isEmpty());
        assertTrue(payments.findByOrder_IdAndIdempotencyKey(order.getId(), "rollback").isEmpty());
        assertEquals(OrderStatus.PENDING,
                orders.findById(Objects.requireNonNull(order.getId())).orElseThrow().getStatus());
    }

    @Test
    void paymentAndRefundReplayDoNotDuplicateNotifications() {
        PaymentRequest request = paymentRequest("success");
        paymentService.initiate(() -> buyer.getEmail(), request);
        paymentService.initiate(() -> buyer.getEmail(), request);
        RefundRequest refund = new RefundRequest();
        refund.setIdempotencyKey("refund");
        paymentService.refund(() -> admin.getEmail(), order.getId(), refund);
        paymentService.refund(() -> admin.getEmail(), order.getId(), refund);

        List<Notification> records = forBuyer();
        assertEquals(3, records.size());
        assertEquals(1, count(records, NotificationType.PAYMENT_SUCCESS));
        assertEquals(1, count(records, NotificationType.ORDER_STATUS_CHANGED));
        assertEquals(1, count(records, NotificationType.PAYMENT_REFUNDED));
        assertTrue(records.stream().anyMatch(notification -> notification.getType() == NotificationType.PAYMENT_REFUNDED
                && notification.getBody().contains("25.00")));
    }

    @Test
    void persistenceFailureDoesNotFailOrRollBackPayment() {
        doThrow(new DataAccessResourceFailureException("storage unavailable"))
                .when(notifications).save(any(Notification.class));

        assertEquals(PaymentStatus.SUCCESS,
                paymentService.initiate(() -> buyer.getEmail(), paymentRequest("failure-test")).getStatus());
        assertEquals(OrderStatus.CONFIRMED,
                orders.findById(Objects.requireNonNull(order.getId())).orElseThrow().getStatus());
        assertEquals(PaymentStatus.SUCCESS, payments.findByOrder_IdAndIdempotencyKey(
                order.getId(), "failure-test").orElseThrow().getStatus());
        assertTrue(forBuyer().isEmpty());
    }

    private PaymentRequest paymentRequest(String key) {
        PaymentRequest request = new PaymentRequest();
        request.setOrderId(order.getId());
        request.setIdempotencyKey(key);
        request.setSimulationMode(SimulationMode.SUCCESS);
        return request;
    }

    private List<Notification> forBuyer() {
        return notifications.findAll().stream()
                .filter(notification -> notification.getRecipient().equals(buyer.getEmail()))
                .collect(Collectors.toList());
    }

    private long count(List<Notification> records, NotificationType type) {
        return records.stream().filter(notification -> notification.getType() == type).count();
    }
}
