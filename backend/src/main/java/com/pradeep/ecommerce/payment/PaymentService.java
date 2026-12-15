package com.pradeep.ecommerce.payment;

import java.security.Principal;

import com.pradeep.ecommerce.exception.OrderNotFoundException;
import com.pradeep.ecommerce.exception.PaymentConflictException;
import com.pradeep.ecommerce.exception.PaymentNotFoundException;
import com.pradeep.ecommerce.exception.UserNotFoundException;
import com.pradeep.ecommerce.notification.PaymentFailedEvent;
import com.pradeep.ecommerce.notification.PaymentRefundedEvent;
import com.pradeep.ecommerce.notification.PaymentSuccessEvent;
import com.pradeep.ecommerce.order.Order;
import com.pradeep.ecommerce.order.OrderRepository;
import com.pradeep.ecommerce.order.OrderService;
import com.pradeep.ecommerce.order.OrderStatus;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import com.pradeep.ecommerce.user.UserRole;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.lang.NonNull;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final PaymentMapper paymentMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final OrderService orderService;

    public PaymentService(PaymentRepository paymentRepository,
                          OrderRepository orderRepository,
                          UserRepository userRepository,
                          PaymentMapper paymentMapper,
                          ApplicationEventPublisher eventPublisher,
                          OrderService orderService) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.paymentMapper = paymentMapper;
        this.eventPublisher = eventPublisher;
        this.orderService = orderService;
    }

    @Transactional
    public PaymentResponse initiate(Principal principal, PaymentRequest request) {
        Order order = getOwnedOrderForUpdate(principal, request.getOrderId());
        Payment replay = findReplay(
                request.getIdempotencyKey(), order.getId(), PaymentOperation.INITIATE);
        if (replay != null) {
            return paymentMapper.toResponse(replay);
        }
        requirePending(order);
        if (paymentRepository.findFirstByOrder_IdOrderByIdDesc(order.getId()).isPresent()) {
            throw new PaymentConflictException(
                    "Payment already exists for this order; use retry if the latest attempt failed");
        }

        Payment payment = new Payment(
                order,
                request.getIdempotencyKey(),
                PaymentOperation.INITIATE,
                PaymentStatus.PENDING);
        payment.setStatus(resultFor(request.getSimulationMode()));
        return paymentMapper.toResponse(saveAndPublish(payment, order));
    }

    @Transactional
    public PaymentResponse retry(Principal principal, Long orderId,
                                 PaymentActionRequest request) {
        Order order = getOwnedOrderForUpdate(principal, orderId);
        Payment replay = findReplay(
                request.getIdempotencyKey(), order.getId(), PaymentOperation.RETRY);
        if (replay != null) {
            return paymentMapper.toResponse(replay);
        }
        requirePending(order);

        Payment latest = paymentRepository.findFirstByOrder_IdOrderByIdDesc(order.getId())
                .orElseThrow(() -> new PaymentNotFoundException(orderId));
        if (latest.getStatus() != PaymentStatus.FAILED) {
            throw new PaymentConflictException("Only a failed payment can be retried");
        }

        Payment retry = new Payment(
                order,
                request.getIdempotencyKey(),
                PaymentOperation.RETRY,
                resultFor(request.getSimulationMode()));
        return paymentMapper.toResponse(saveAndPublish(retry, order));
    }

    @Transactional
    public PaymentResponse refund(Principal principal, Long orderId,
                                  RefundRequest request) {
        User user = getUser(principal);
        if (user.getRole() != UserRole.ADMIN) {
            throw new AccessDeniedException("Admin role required");
        }
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        Payment replay = findReplay(
                request.getIdempotencyKey(), order.getId(), PaymentOperation.REFUND);
        if (replay != null) {
            return paymentMapper.toResponse(replay);
        }

        Payment latest = paymentRepository.findFirstByOrder_IdOrderByIdDesc(order.getId())
                .orElseThrow(() -> new PaymentNotFoundException(orderId));
        if (latest.getStatus() != PaymentStatus.SUCCESS) {
            throw new PaymentConflictException("Only a successful payment can be refunded");
        }

        Payment refund = new Payment(
                order,
                request.getIdempotencyKey(),
                PaymentOperation.REFUND,
                PaymentStatus.REFUNDED,
                latest.getAmount());
        Payment saved = paymentRepository.save(refund);
        eventPublisher.publishEvent(new PaymentRefundedEvent(
                order.getId(), order.getUser().getEmail(), saved.getAmount()));
        return paymentMapper.toResponse(saved);
    }

    public PaymentResponse findByOrderId(Principal principal, Long orderId) {
        Order order = getOwnedOrder(principal, orderId);
        Payment payment = paymentRepository.findFirstByOrder_IdOrderByIdDesc(order.getId())
                .orElseThrow(() -> new PaymentNotFoundException(orderId));
        return paymentMapper.toResponse(payment);
    }

    private Payment findReplay(String key, Long orderId, PaymentOperation operation) {
        Payment payment = paymentRepository.findByOrder_IdAndIdempotencyKey(orderId, key).orElse(null);
        if (payment == null) {
            return null;
        }
        if (payment.getOperation() != operation) {
            throw new PaymentConflictException(
                    "Idempotency key has already been used for a different operation on this order");
        }
        return payment;
    }

    private PaymentStatus resultFor(SimulationMode mode) {
        return mode == SimulationMode.SUCCESS ? PaymentStatus.SUCCESS : PaymentStatus.FAILED;
    }

    private Payment saveAndPublish(@NonNull Payment payment, Order order) {
        Payment saved = paymentRepository.save(payment);
        if (saved.getStatus() == PaymentStatus.SUCCESS) {
            orderService.confirmPayment(order);
            eventPublisher.publishEvent(new PaymentSuccessEvent(
                    order.getId(),
                    order.getUser().getEmail(),
                    saved.getAmount()));
        } else {
            eventPublisher.publishEvent(new PaymentFailedEvent(
                    order.getId(),
                    order.getUser().getEmail(),
                    saved.getAmount(),
                    saved.getFailureReason()));
        }
        return saved;
    }

    private void requirePending(Order order) {
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new PaymentConflictException("Payment requires a pending order");
        }
    }

    private Order getOwnedOrder(Principal principal, Long orderId) {
        User user = getUser(principal);
        return orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    private Order getOwnedOrderForUpdate(Principal principal, Long orderId) {
        User user = getUser(principal);
        return orderRepository.findByIdAndUserIdForUpdate(orderId, user.getId())
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    private User getUser(Principal principal) {
        return userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new UserNotFoundException(principal.getName()));
    }
}
