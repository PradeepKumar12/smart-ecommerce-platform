package com.pradeep.ecommerce.cart;

import java.math.BigDecimal;
import java.util.List;

public class CartResponse {

    private final Long cartId;
    private final Long userId;
    private final List<CartItemResponse> items;
    private final BigDecimal total;

    public CartResponse(Long cartId, Long userId, List<CartItemResponse> items) {
        this.cartId = cartId;
        this.userId = userId;
        this.items = items;
        this.total = items.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getCartId() {
        return cartId;
    }

    public Long getUserId() {
        return userId;
    }

    public List<CartItemResponse> getItems() {
        return items;
    }

    public BigDecimal getTotal() {
        return total;
    }
}
