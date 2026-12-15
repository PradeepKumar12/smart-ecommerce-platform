package com.pradeep.ecommerce.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.pradeep.ecommerce.cart.Cart;
import com.pradeep.ecommerce.cart.CartRepository;
import com.pradeep.ecommerce.exception.EmptyCartException;
import com.pradeep.ecommerce.exception.InvalidOrderStatusTransitionException;
import com.pradeep.ecommerce.exception.OrderNotFoundException;
import com.pradeep.ecommerce.inventory.InventoryService;
import com.pradeep.ecommerce.notification.OrderStatusChangedEvent;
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
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(2L);
        when(owner.getEmail()).thenReturn("owner@example.com");
        Order order = new Order(owner);
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com"))
                .thenReturn(Optional.of(user));
        when(orderRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);
        OrderStatusRequest request = new OrderStatusRequest();
        request.setStatus(OrderStatus.CONFIRMED);

        List<Object> events = new ArrayList<>();
        OrderService service = new OrderService(
                orderRepository, cartRepository, userRepository, inventoryService, events::add);
        OrderResponse response = service.updateStatus(principal, 5L, request, true);

        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        assertEquals(OrderStatus.CONFIRMED, response.getStatus());
        verify(orderRepository).save(order);
        assertEquals(1, events.size());
        assertEquals("owner@example.com", ((OrderStatusChangedEvent) events.get(0)).getRecipientEmail());
    }

    @Test
    void customerCannotConfirmTheirOwnOrder() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        Order order = new Order(user);
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com"))
                .thenReturn(Optional.of(user));
        when(orderRepository.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(order));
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
        when(orderRepository.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(order));
        OrderStatusRequest request = new OrderStatusRequest();
        request.setStatus(OrderStatus.PENDING);

        assertThrows(InvalidOrderStatusTransitionException.class,
                () -> orderService.updateStatus(principal, 5L, request));
    }

    @Test
    void everyStatusPairFollowsTheRoleSpecificTransitionRules() {
        Set<String> allowedForAdmin = Set.of(
                "PENDING:CONFIRMED", "CONFIRMED:SHIPPED", "SHIPPED:DELIVERED",
                "PENDING:CANCELLED", "CONFIRMED:CANCELLED");
        Set<String> allowedForOwner = Set.of("PENDING:CANCELLED", "CONFIRMED:CANCELLED");
        for (boolean administrator : new boolean[] {false, true}) {
            for (OrderStatus current : OrderStatus.values()) {
                for (OrderStatus requested : OrderStatus.values()) {
                    String transition = current + ":" + requested;
                    boolean allowed = (administrator ? allowedForAdmin : allowedForOwner).contains(transition);
                    assertTransition(current, requested, administrator, allowed);
                }
            }
        }
    }

    private void assertTransition(OrderStatus current, OrderStatus requested,
                                  boolean administrator, boolean allowed) {
        OrderRepository orders = mock(OrderRepository.class);
        UserRepository users = mock(UserRepository.class);
        User actor = mock(User.class);
        User owner = mock(User.class);
        Order order = new Order(owner);
        order.setStatus(current);
        when(users.findByEmailIgnoreCase("pradeep@example.com")).thenReturn(Optional.of(actor));
        if (administrator) {
            when(orders.findByIdForUpdate(5L)).thenReturn(Optional.of(order));
        } else {
            when(actor.getId()).thenReturn(1L);
            when(orders.findByIdAndUserIdForUpdate(5L, 1L)).thenReturn(Optional.of(order));
        }
        OrderService service = new OrderService(orders, cartRepository, users, inventoryService, eventPublisher);
        OrderStatusRequest request = new OrderStatusRequest();
        request.setStatus(requested);
        String context = (administrator ? "admin " : "owner ") + current + " -> " + requested;
        if (allowed) {
            when(owner.getId()).thenReturn(2L);
            when(owner.getEmail()).thenReturn("owner@example.com");
            when(orders.save(order)).thenReturn(order);
            assertEquals(requested, service.updateStatus(principal, 5L, request, administrator).getStatus(), context);
        } else {
            assertThrows(InvalidOrderStatusTransitionException.class,
                    () -> service.updateStatus(principal, 5L, request, administrator), context);
        }
    }
}
