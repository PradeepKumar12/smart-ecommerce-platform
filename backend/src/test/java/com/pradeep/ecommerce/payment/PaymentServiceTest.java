package com.pradeep.ecommerce.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.Optional;

import com.pradeep.ecommerce.exception.PaymentConflictException;
import com.pradeep.ecommerce.order.Order;
import com.pradeep.ecommerce.order.OrderRepository;
import com.pradeep.ecommerce.order.OrderService;
import com.pradeep.ecommerce.order.OrderStatus;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import com.pradeep.ecommerce.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private OrderService orderService;

    private PaymentService paymentService;
    private Principal principal;
    private User user;
    private Order order;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(
                paymentRepository, orderRepository, userRepository, new PaymentMapper(),
                eventPublisher, orderService);
        principal = () -> "buyer@example.com";
        user = mock(User.class);
        order = mock(Order.class);
        when(userRepository.findByEmailIgnoreCase("buyer@example.com"))
                .thenReturn(Optional.of(user));
    }

    @Test
    void initiateStoresSimulatedSuccess() {
        stubOwnedOrder();
        when(order.getStatus()).thenReturn(OrderStatus.PENDING);
        when(paymentRepository.findByOrder_IdAndIdempotencyKey(12L, "key-1")).thenReturn(Optional.empty());
        when(order.getTotalAmount()).thenReturn(new BigDecimal("25.50"));
        when(paymentRepository.findFirstByOrder_IdOrderByIdDesc(12L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(order.getUser()).thenReturn(user);
        when(user.getEmail()).thenReturn("buyer@example.com");
        PaymentRequest request = initiateRequest("key-1", SimulationMode.SUCCESS);

        PaymentResponse response = paymentService.initiate(principal, request);

        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
        assertEquals(PaymentOperation.INITIATE, response.getOperation());
        assertEquals(new BigDecimal("25.50"), response.getAmount());
        verify(orderService).confirmPayment(order);
        verify(eventPublisher).publishEvent(any(com.pradeep.ecommerce.notification.PaymentSuccessEvent.class));
    }

    @Test
    void repeatedInitiateWithSameKeyReturnsOriginalResult() {
        stubOwnedOrder();
        Payment existing = mock(Payment.class);
        when(paymentRepository.findByOrder_IdAndIdempotencyKey(12L, "key-1")).thenReturn(Optional.of(existing));
        when(existing.getOrderId()).thenReturn(12L);
        when(existing.getOperation()).thenReturn(PaymentOperation.INITIATE);
        when(existing.getId()).thenReturn(2L);
        when(existing.getAmount()).thenReturn(new BigDecimal("25.50"));
        when(existing.getStatus()).thenReturn(PaymentStatus.FAILED);
        when(existing.getIdempotencyKey()).thenReturn("key-1");

        PaymentResponse response = paymentService.initiate(
                principal, initiateRequest("key-1", SimulationMode.SUCCESS));

        assertEquals(PaymentStatus.FAILED, response.getStatus());
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void retryFailedPaymentCreatesSuccessfulRetry() {
        stubOwnedOrder();
        when(order.getStatus()).thenReturn(OrderStatus.PENDING);
        Payment previous = mock(Payment.class);
        when(paymentRepository.findByOrder_IdAndIdempotencyKey(12L, "retry-1")).thenReturn(Optional.empty());
        when(paymentRepository.findFirstByOrder_IdOrderByIdDesc(12L))
                .thenReturn(Optional.of(previous));
        when(order.getTotalAmount()).thenReturn(new BigDecimal("25.50"));
        when(order.getUser()).thenReturn(user);
        when(user.getEmail()).thenReturn("buyer@example.com");
        when(previous.getStatus()).thenReturn(PaymentStatus.FAILED);
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        PaymentActionRequest request = retryRequest("retry-1", SimulationMode.SUCCESS);

        PaymentResponse response = paymentService.retry(principal, 12L, request);

        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
        assertEquals(PaymentOperation.RETRY, response.getOperation());
        verify(eventPublisher).publishEvent(any(com.pradeep.ecommerce.notification.PaymentSuccessEvent.class));
    }

    @Test
    void retryRejectsSuccessfulPayment() {
        stubOwnedOrder();
        when(order.getStatus()).thenReturn(OrderStatus.PENDING);
        Payment previous = mock(Payment.class);
        when(paymentRepository.findByOrder_IdAndIdempotencyKey(12L, "retry-1")).thenReturn(Optional.empty());
        when(paymentRepository.findFirstByOrder_IdOrderByIdDesc(12L))
                .thenReturn(Optional.of(previous));
        when(previous.getStatus()).thenReturn(PaymentStatus.SUCCESS);

        assertThrows(
                PaymentConflictException.class,
                () -> paymentService.retry(
                        principal, 12L, retryRequest("retry-1", SimulationMode.SUCCESS)));
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void refundSuccessfulPaymentCreatesRefundRecord() {
        when(user.getRole()).thenReturn(UserRole.ADMIN);
        when(order.getId()).thenReturn(12L);
        when(order.getUser()).thenReturn(user);
        when(user.getEmail()).thenReturn("buyer@example.com");
        when(orderRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(order));
        Payment previous = mock(Payment.class);
        when(paymentRepository.findByOrder_IdAndIdempotencyKey(12L, "refund-1")).thenReturn(Optional.empty());
        when(paymentRepository.findFirstByOrder_IdOrderByIdDesc(12L))
                .thenReturn(Optional.of(previous));
        when(previous.getStatus()).thenReturn(PaymentStatus.SUCCESS);
        when(previous.getAmount()).thenReturn(new BigDecimal("25.50"));
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        RefundRequest request = new RefundRequest();
        request.setIdempotencyKey("refund-1");

        PaymentResponse response = paymentService.refund(principal, 12L, request);

        assertEquals(PaymentStatus.REFUNDED, response.getStatus());
        assertEquals(PaymentOperation.REFUND, response.getOperation());
    }

    @Test
    void idempotencyKeyCannotBeReusedForDifferentOperation() {
        stubOwnedOrder();
        Payment existing = mock(Payment.class);
        when(paymentRepository.findByOrder_IdAndIdempotencyKey(12L, "key-1")).thenReturn(Optional.of(existing));
        when(existing.getOperation()).thenReturn(PaymentOperation.INITIATE);

        assertThrows(
                PaymentConflictException.class,
                () -> paymentService.retry(
                        principal, 12L, retryRequest("key-1", SimulationMode.SUCCESS)));
    }

    private void stubOwnedOrder() {
        when(user.getId()).thenReturn(7L);
        when(order.getId()).thenReturn(12L);
        when(orderRepository.findByIdAndUserIdForUpdate(12L, 7L)).thenReturn(Optional.of(order));
    }

    private PaymentRequest initiateRequest(String key, SimulationMode mode) {
        PaymentRequest request = new PaymentRequest();
        request.setOrderId(12L);
        request.setIdempotencyKey(key);
        request.setSimulationMode(mode);
        return request;
    }

    private PaymentActionRequest retryRequest(String key, SimulationMode mode) {
        PaymentActionRequest request = new PaymentActionRequest();
        request.setIdempotencyKey(key);
        request.setSimulationMode(mode);
        return request;
    }
}
