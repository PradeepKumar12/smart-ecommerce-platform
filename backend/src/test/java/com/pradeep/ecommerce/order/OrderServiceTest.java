package com.pradeep.ecommerce.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.util.ArrayList;
import java.util.Optional;

import com.pradeep.ecommerce.cart.Cart;
import com.pradeep.ecommerce.cart.CartRepository;
import com.pradeep.ecommerce.exception.EmptyCartException;
import com.pradeep.ecommerce.exception.InvalidOrderStatusTransitionException;
import com.pradeep.ecommerce.exception.OrderNotFoundException;
import com.pradeep.ecommerce.inventory.InventoryService;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.ApplicationEventPublisher;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private OrderService orderService;
    private Principal principal;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                orderRepository, cartRepository, userRepository, inventoryService, eventPublisher);
        principal = () -> "pradeep@example.com";
    }

    @Test
    void checkoutRejectsEmptyCart() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com"))
                .thenReturn(Optional.of(user));
        Cart cart = mock(Cart.class);
        when(cart.getItems()).thenReturn(new ArrayList<>());
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

        assertThrows(EmptyCartException.class, () -> orderService.checkout(principal));
    }

    @Test
    void findByIdRejectsAnotherUsersOrder() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com"))
                .thenReturn(Optional.of(user));
        when(orderRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(
                OrderNotFoundException.class,
                () -> orderService.findById(principal, 99L));
    }

    @Test
    void administratorAdvancesOrderStatus() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("pradeep@example.com");
        Order order = new Order(user);
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com"))
                .thenReturn(Optional.of(user));
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);
        OrderStatusRequest request = new OrderStatusRequest();
        request.setStatus(OrderStatus.CONFIRMED);

        OrderResponse response = orderService.updateStatus(principal, 5L, request, true);

        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        assertEquals(OrderStatus.CONFIRMED, response.getStatus());
        verify(orderRepository).save(order);
        verify(eventPublisher).publishEvent(
                org.mockito.ArgumentMatchers.any(
                        com.pradeep.ecommerce.notification.OrderStatusChangedEvent.class));
    }

    @Test
    void customerCannotConfirmTheirOwnOrder() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        Order order = new Order(user);
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com"))
                .thenReturn(Optional.of(user));
        when(orderRepository.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(order));
        OrderStatusRequest request = new OrderStatusRequest();
        request.setStatus(OrderStatus.CONFIRMED);

        assertThrows(InvalidOrderStatusTransitionException.class,
                () -> orderService.updateStatus(principal, 5L, request));
    }

    @Test
    void cancelledOrderCannotBeReopened() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        Order order = new Order(user);
        order.setStatus(OrderStatus.CANCELLED);
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com"))
                .thenReturn(Optional.of(user));
        when(orderRepository.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(order));
        OrderStatusRequest request = new OrderStatusRequest();
        request.setStatus(OrderStatus.PENDING);

        assertThrows(InvalidOrderStatusTransitionException.class,
                () -> orderService.updateStatus(principal, 5L, request));
    }
}
