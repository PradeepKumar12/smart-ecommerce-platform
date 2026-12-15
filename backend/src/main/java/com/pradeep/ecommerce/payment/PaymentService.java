package com.pradeep.ecommerce.payment;

import java.security.Principal;

import com.pradeep.ecommerce.exception.OrderNotFoundException;
import com.pradeep.ecommerce.exception.PaymentConflictException;
import com.pradeep.ecommerce.exception.PaymentNotFoundException;
import com.pradeep.ecommerce.exception.UserNotFoundException;
import com.pradeep.ecommerce.notification.PaymentSuccessEvent;
import com.pradeep.ecommerce.order.Order;
import com.pradeep.ecommerce.order.OrderRepository;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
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

    public PaymentService(PaymentRepository paymentRepository,
                          OrderRepository orderRepository,
                          UserRepository userRepository,
                          PaymentMapper paymentMapper,
                          ApplicationEventPublisher eventPublisher) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.paymentMapper = paymentMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public PaymentResponse initiate(Principal principal, PaymentRequest request) {
        Order order = getOwnedOrderForUpdate(principal, request.getOrderId());
        Payment replay = findReplay(
                request.getIdempotencyKey(), order.getId(), PaymentOperation.INITIATE);
        if (replay != null) {
            return paymentMapper.toResponse(replay);
        }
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
        return paymentMapper.toResponse(saveAndPublishIfSuccessful(payment, order));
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
        return paymentMapper.toResponse(saveAndPublishIfSuccessful(retry, order));
    }

    @Transactional
    public PaymentResponse refund(Principal principal, Long orderId,
                                  RefundRequest request) {
        Order order = getOwnedOrderForUpdate(principal, orderId);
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
                PaymentStatus.REFUNDED);
        return paymentMapper.toResponse(paymentRepository.save(refund));
    }

    public PaymentResponse findByOrderId(Principal principal, Long orderId) {
        Order order = getOwnedOrder(principal, orderId);
        Payment payment = paymentRepository.findFirstByOrder_IdOrderByIdDesc(order.getId())
                .orElseThrow(() -> new PaymentNotFoundException(orderId));
        return paymentMapper.toResponse(payment);
    }

    private Payment findReplay(String key, Long orderId, PaymentOperation operation) {
        Payment payment = paymentRepository.findByIdempotencyKey(key).orElse(null);
        if (payment == null) {
            return null;
        }
        if (!payment.getOrderId().equals(orderId) || payment.getOperation() != operation) {
            throw new PaymentConflictException(
                    "Idempotency key has already been used for a different request");
        }
        return payment;
    }

    private PaymentStatus resultFor(SimulationMode mode) {
        return mode == SimulationMode.SUCCESS ? PaymentStatus.SUCCESS : PaymentStatus.FAILED;
    }

    private Payment saveAndPublishIfSuccessful(Payment payment, Order order) {
        Payment saved = paymentRepository.save(payment);
        if (saved.getStatus() == PaymentStatus.SUCCESS) {
            eventPublisher.publishEvent(new PaymentSuccessEvent(
                    order.getId(),
                    order.getUser().getEmail(),
                    saved.getAmount()));
        }
        return saved;
    }

    private Order getOwnedOrder(Principal principal, Long orderId) {
        User user = userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new UserNotFoundException(principal.getName()));
        return orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    private Order getOwnedOrderForUpdate(Principal principal, Long orderId) {
        User user = userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new UserNotFoundException(principal.getName()));
        return orderRepository.findByIdAndUserIdForUpdate(orderId, user.getId())
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}
