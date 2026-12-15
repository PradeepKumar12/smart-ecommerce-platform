package com.pradeep.ecommerce.order;

import java.security.Principal;
import java.util.List;
import java.util.stream.Collectors;

import com.pradeep.ecommerce.cart.Cart;
import com.pradeep.ecommerce.cart.CartItem;
import com.pradeep.ecommerce.cart.CartRepository;
import com.pradeep.ecommerce.exception.EmptyCartException;
import com.pradeep.ecommerce.exception.InvalidOrderStatusTransitionException;
import com.pradeep.ecommerce.exception.OrderNotFoundException;
import com.pradeep.ecommerce.exception.UserNotFoundException;
import com.pradeep.ecommerce.inventory.InventoryService;
import com.pradeep.ecommerce.notification.OrderConfirmationEvent;
import com.pradeep.ecommerce.notification.OrderStatusChangedEvent;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final InventoryService inventoryService;
    private final ApplicationEventPublisher eventPublisher;

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository,
                        UserRepository userRepository, InventoryService inventoryService,
                        ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.userRepository = userRepository;
        this.inventoryService = inventoryService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public OrderResponse checkout(Principal principal) {
        User user = getUser(principal);
        Cart cart = cartRepository.findByUserId(user.getId()).orElse(null);
        if (cart == null || cart.getItems().isEmpty()) {
            throw new EmptyCartException();
        }

        Order order = new Order(user);
        for (CartItem cartItem : cart.getItems()) {
            inventoryService.deduct(
                    cartItem.getProduct().getId(),
                    cartItem.getQuantity());
            order.addItem(new OrderItem(
                    cartItem.getProduct(),
                    cartItem.getQuantity()));
        }
        Order saved = orderRepository.save(order);
        eventPublisher.publishEvent(new OrderConfirmationEvent(
                saved.getId(),
                user.getEmail(),
                saved.getTotalAmount()));

        cart.getItems().clear();
        cartRepository.save(cart);
        return new OrderResponse(saved);
    }

    public List<OrderResponse> findHistory(Principal principal) {
        User user = getUser(principal);
        return orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(OrderResponse::new)
                .collect(Collectors.toList());
    }

    public OrderResponse findById(Principal principal, Long orderId) {
        User user = getUser(principal);
        Order order = orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        return new OrderResponse(order);
    }

    @Transactional
    public OrderResponse updateStatus(Principal principal, Long orderId,
                                      OrderStatusRequest request) {
        return updateStatus(principal, orderId, request, false);
    }

    @Transactional
    public OrderResponse updateStatus(Principal principal, Long orderId,
                                      OrderStatusRequest request, boolean administrator) {
        User user = getUser(principal);
        Order order = (administrator
                ? orderRepository.findById(orderId)
                : orderRepository.findByIdAndUserId(orderId, user.getId()))
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        OrderStatus previousStatus = order.getStatus();
        if (!isStatusTransitionAllowed(previousStatus, request.getStatus(), administrator)) {
            throw new InvalidOrderStatusTransitionException(previousStatus, request.getStatus());
        }
        if (previousStatus != OrderStatus.CANCELLED
                && request.getStatus() == OrderStatus.CANCELLED) {
            for (com.pradeep.ecommerce.order.OrderItem item : order.getItems()) {
                inventoryService.restore(item.getProductId(), item.getQuantity());
            }
        }
        order.setStatus(request.getStatus());
        Order saved = orderRepository.save(order);
        if (previousStatus != request.getStatus()) {
            eventPublisher.publishEvent(new OrderStatusChangedEvent(
                    saved.getId(),
                    user.getEmail(),
                    previousStatus,
                    request.getStatus()));
        }
        return new OrderResponse(saved);
    }

    private boolean isStatusTransitionAllowed(OrderStatus current, OrderStatus requested,
                                              boolean administrator) {
        if (current == requested) {
            return true;
        }
        if (requested == OrderStatus.CANCELLED) {
            return current == OrderStatus.PENDING
                    || (administrator && current == OrderStatus.CONFIRMED);
        }
        if (!administrator) {
            return false;
        }
        return (current == OrderStatus.PENDING && requested == OrderStatus.CONFIRMED)
                || (current == OrderStatus.CONFIRMED && requested == OrderStatus.SHIPPED)
                || (current == OrderStatus.SHIPPED && requested == OrderStatus.DELIVERED);
    }

    private User getUser(Principal principal) {
        return userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new UserNotFoundException(principal.getName()));
    }
}
