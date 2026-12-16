package com.pradeep.ecommerce.admin;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.pradeep.ecommerce.product.Product;

public class AdminProductResponse {
    private final Long id;
    private final String name;
    private final String description;
    private final BigDecimal price;
    private final Integer stockQuantity;
    private final Long sellerId;
    private final Boolean active;
    private final LocalDateTime createdAt;

    public AdminProductResponse(Product product) {
        id = product.getId();
        name = product.getName();
        description = product.getDescription();
        price = product.getPrice();
        stockQuantity = product.getStockQuantity();
        sellerId = product.getSellerId();
        active = Boolean.TRUE.equals(product.getActive());
        createdAt = product.getCreatedAt();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public Integer getStockQuantity() { return stockQuantity; }
    public Long getSellerId() { return sellerId; }
    public Boolean getActive() { return active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
