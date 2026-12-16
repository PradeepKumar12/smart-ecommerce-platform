package com.pradeep.ecommerce.cart;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.util.ArrayList;
import java.util.Optional;

import com.pradeep.ecommerce.exception.CartItemNotFoundException;
import com.pradeep.ecommerce.exception.InsufficientStockException;
import com.pradeep.ecommerce.exception.ProductNotFoundException;
import com.pradeep.ecommerce.product.Product;
import com.pradeep.ecommerce.product.ProductRepository;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartMapper cartMapper;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    private CartService cartService;
    private Principal principal;

    @BeforeEach
    void setUp() {
        cartService = new CartService(
                cartRepository, cartMapper, productRepository, userRepository);
        principal = () -> "pradeep@example.com";
    }

    @Test
    void addRejectsMissingProduct() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com"))
                .thenReturn(Optional.of(user));
        Cart cart = mock(Cart.class);
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        CartRequest request = request(99L, 2);

        assertThrows(
                ProductNotFoundException.class,
                () -> cartService.add(principal, request));
    }

    @Test
    void addCreatesCartItemForExistingProduct() {
        User user = mock(User.class);
        Product product = mock(Product.class);
        when(user.getId()).thenReturn(1L);
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com"))
                .thenReturn(Optional.of(user));
        Cart cart = mock(Cart.class);
        when(cart.getItems()).thenReturn(new ArrayList<>());
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(product.getStockQuantity()).thenReturn(10);
        when(product.getActive()).thenReturn(true);

        cartService.add(principal, request(10L, 2));

        verify(cart).addItem(org.mockito.ArgumentMatchers.any(CartItem.class));
        verify(cartRepository).save(cart);
    }

    @Test
    void addRejectsQuantityOverflowWithoutModifyingCart() {
        User user = mock(User.class);
        Product product = mock(Product.class);
        when(user.getId()).thenReturn(1L);
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com")).thenReturn(Optional.of(user));
        when(product.getId()).thenReturn(10L);
        when(product.getName()).thenReturn("Product");
        when(product.getStockQuantity()).thenReturn(Integer.MAX_VALUE);
        when(product.getActive()).thenReturn(true);
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        Cart cart = new Cart(user);
        CartItem item = new CartItem(product, Integer.MAX_VALUE);
        cart.addItem(item);
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

        InsufficientStockException error = assertThrows(InsufficientStockException.class,
                () -> cartService.add(principal, request(10L, 1)));

        assertEquals(Integer.MAX_VALUE, item.getQuantity());
        assertEquals("Insufficient stock for Product: available=2147483647, requested=2147483648",
                error.getMessage());
        verify(cartRepository, never()).save(cart);
    }

    @Test
    void updateRejectsExcessStockWithoutModifyingCart() {
        User user = mock(User.class);
        Product product = mock(Product.class);
        when(user.getId()).thenReturn(1L);
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com")).thenReturn(Optional.of(user));
        when(product.getId()).thenReturn(10L);
        when(product.getName()).thenReturn("Product");
        when(product.getStockQuantity()).thenReturn(2);
        Cart cart = new Cart(user);
        CartItem item = new CartItem(product, 1);
        cart.addItem(item);
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

        assertThrows(InsufficientStockException.class,
                () -> cartService.updateQuantity(principal, 10L, quantityRequest(3)));

        assertEquals(1, item.getQuantity());
        verify(cartRepository, never()).save(cart);
    }

    @Test
    void updateRejectsMissingCartItem() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(userRepository.findByEmailIgnoreCase("pradeep@example.com"))
                .thenReturn(Optional.of(user));
        Cart cart = mock(Cart.class);
        when(cart.getItems()).thenReturn(new ArrayList<>());
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        QuantityRequest request = quantityRequest(3);

        assertThrows(
                CartItemNotFoundException.class,
                () -> cartService.updateQuantity(principal, 99L, request));
    }

    private CartRequest request(Long productId, int quantity) {
        CartRequest request = new CartRequest();
        request.setProductId(productId);
        request.setQuantity(quantity);
        return request;
    }

    private QuantityRequest quantityRequest(int quantity) {
        QuantityRequest request = new QuantityRequest();
        request.setQuantity(quantity);
        return request;
    }
}
