package com.pradeep.ecommerce.seller;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import com.pradeep.ecommerce.order.Order;
import com.pradeep.ecommerce.order.OrderStatus;

public class SellerOrderResponse {
    private final Long id;
    private final OrderStatus status;
    private final BigDecimal sellerSubtotal;
    private final LocalDateTime createdAt;
    private final List<SellerOrderItemResponse> items;

    public SellerOrderResponse(Order order, Long sellerId) {
        id = order.getId();
        status = order.getStatus();
        createdAt = order.getCreatedAt();
        items = order.getItems().stream()
                .filter(item -> sellerId.equals(item.getSellerId()))
                .map(SellerOrderItemResponse::new)
                .collect(Collectors.toList());
        sellerSubtotal = items.stream()
                .map(SellerOrderItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getId() { return id; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getSellerSubtotal() { return sellerSubtotal; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<SellerOrderItemResponse> getItems() { return items; }
}
