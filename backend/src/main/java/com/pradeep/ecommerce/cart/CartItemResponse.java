package com.pradeep.ecommerce.cart;

import java.math.BigDecimal;

public class CartItemResponse {

    private final Long itemId;
    private final Long productId;
    private final String productName;
    private final BigDecimal price;
    private final Integer quantity;
    private final BigDecimal subtotal;

    public CartItemResponse(Long itemId, Long productId, String productName,
                            BigDecimal price, Integer quantity) {
        this.itemId = itemId;
        this.productId = productId;
        this.productName = productName;
        this.price = price;
        this.quantity = quantity;
        this.subtotal = price.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getItemId() {
        return itemId;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }
}
