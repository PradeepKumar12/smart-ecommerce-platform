package com.pradeep.ecommerce.notification;

import com.pradeep.ecommerce.order.OrderStatus;

public class OrderStatusChangedEvent {

    private final Long orderId;
    private final String recipientEmail;
    private final OrderStatus previousStatus;
    private final OrderStatus newStatus;

    public OrderStatusChangedEvent(Long orderId, String recipientEmail,
                                   OrderStatus previousStatus, OrderStatus newStatus) {
        this.orderId = orderId;
        this.recipientEmail = recipientEmail;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public OrderStatus getPreviousStatus() {
        return previousStatus;
    }

    public OrderStatus getNewStatus() {
        return newStatus;
    }
}
