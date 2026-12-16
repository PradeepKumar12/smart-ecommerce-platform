package com.pradeep.ecommerce.cart;

import java.security.Principal;
import java.util.Optional;

import com.pradeep.ecommerce.exception.CartItemNotFoundException;
import com.pradeep.ecommerce.exception.InsufficientStockException;
import com.pradeep.ecommerce.exception.ProductNotFoundException;
import com.pradeep.ecommerce.exception.UserNotFoundException;
import com.pradeep.ecommerce.product.Product;
import com.pradeep.ecommerce.product.ProductRepository;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CartService {

    private final CartRepository cartRepository;
    private final CartMapper cartMapper;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartService(CartRepository cartRepository, CartMapper cartMapper,
                       ProductRepository productRepository, UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.cartMapper = cartMapper;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CartResponse view(Principal principal) {
        Cart cart = getOrCreateCart(principal);
        return cartMapper.toResponse(cart);
    }

    @Transactional
    public CartResponse add(Principal principal, CartRequest request) {
        Cart cart = getOrCreateCart(principal);
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ProductNotFoundException(request.getProductId()));
        if (Boolean.FALSE.equals(product.getActive())) {
            throw new ProductNotFoundException(request.getProductId());
        }

        Optional<CartItem> existing = cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(product.getId()))
                .findFirst();
        long quantity = request.getQuantity().longValue()
                + (existing.isPresent() ? existing.get().getQuantity().longValue() : 0L);
        validateStock(product, quantity);
        if (existing.isPresent()) {
            CartItem item = existing.get();
            item.setQuantity((int) quantity);
        } else {
            cart.addItem(new CartItem(product, request.getQuantity()));
        }

        return cartMapper.toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse updateQuantity(Principal principal, Long productId,
                                       QuantityRequest request) {
        Cart cart = getOrCreateCart(principal);
        CartItem item = findCartItem(cart, productId);
        validateStock(item.getProduct(), request.getQuantity());
        item.setQuantity(request.getQuantity());
        return cartMapper.toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse remove(Principal principal, Long productId) {
        Cart cart = getOrCreateCart(principal);
        CartItem item = findCartItem(cart, productId);
        cart.removeItem(item);
        return cartMapper.toResponse(cartRepository.save(cart));
    }

    private Cart getOrCreateCart(Principal principal) {
        User user = userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new UserNotFoundException(principal.getName()));
        return cartRepository.findByUserId(user.getId())
                .orElseGet(() -> cartRepository.save(new Cart(user)));
    }

    private CartItem findCartItem(Cart cart, Long productId) {
        return cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new CartItemNotFoundException(productId));
    }

    private void validateStock(Product product, long quantity) {
        if (quantity > product.getStockQuantity()) {
            throw new InsufficientStockException(product.getName(), product.getStockQuantity(), quantity);
        }
    }
}
