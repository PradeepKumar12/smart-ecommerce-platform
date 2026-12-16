package com.pradeep.ecommerce.seller;

import java.math.BigDecimal;

public class SellerOrderItemResponse {
    private final Long id;
    private final Long productId;
    private final String productName;
    private final BigDecimal unitPrice;
    private final Integer quantity;
    private final BigDecimal subtotal;

    public SellerOrderItemResponse(com.pradeep.ecommerce.order.OrderItem item) {
        id = item.getId();
        productId = item.getProductId();
        productName = item.getProductName();
        unitPrice = item.getUnitPrice();
        quantity = item.getQuantity();
        subtotal = item.getSubtotal();
    }

    public Long getId() { return id; }
    public Long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public Integer getQuantity() { return quantity; }
    public BigDecimal getSubtotal() { return subtotal; }
}
