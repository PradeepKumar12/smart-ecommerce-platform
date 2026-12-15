package com.pradeep.ecommerce.inventory;

import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.PrePersist;
import javax.persistence.Table;

@Entity
@Table(name = "inventory_movements")
public class InventoryMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false, updatable = false)
    private Long productId;

    @Column(name = "order_id", updatable = false)
    private Long orderId;

    @Column(name = "quantity_change", nullable = false, updatable = false)
    private Integer quantityChange;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private InventoryMovementReason reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected InventoryMovement() {
    }

    InventoryMovement(Long productId, Long orderId, int quantityChange, InventoryMovementReason reason) {
        this.productId = productId;
        this.orderId = orderId;
        this.quantityChange = quantityChange;
        this.reason = reason;
    }

    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
    }

    public Long getProductId() {
        return productId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Integer getQuantityChange() {
        return quantityChange;
    }

    public InventoryMovementReason getReason() {
        return reason;
    }
}
