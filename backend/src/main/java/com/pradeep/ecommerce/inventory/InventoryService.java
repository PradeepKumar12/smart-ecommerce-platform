package com.pradeep.ecommerce.inventory;

import java.util.Objects;

import com.pradeep.ecommerce.exception.InsufficientStockException;
import com.pradeep.ecommerce.exception.InventoryCapacityException;
import com.pradeep.ecommerce.exception.ProductNotFoundException;
import com.pradeep.ecommerce.product.Product;
import com.pradeep.ecommerce.product.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InventoryService {

    private final ProductRepository productRepository;
    private final InventoryMovementRepository movementRepository;

    public InventoryService(ProductRepository productRepository, InventoryMovementRepository movementRepository) {
        this.productRepository = productRepository;
        this.movementRepository = movementRepository;
    }

    public void deduct(Long productId, int quantity, Long orderId) {
        validateQuantity(quantity);
        Objects.requireNonNull(orderId, "Order id is required");
        if (productRepository.deductStockIfAvailable(productId, quantity) == 0) {
            ProductRepository.StockState product = stockState(productId);
            throw new InsufficientStockException(
                    product.getName(),
                    product.getStockQuantity(),
                    quantity);
        }
        record(productId, orderId, -quantity, InventoryMovementReason.ORDER_CHECKOUT);
    }

    public void restore(Long productId, int quantity, Long orderId) {
        validateQuantity(quantity);
        Objects.requireNonNull(orderId, "Order id is required");
        if (productRepository.restoreStockWithinCapacity(productId, quantity, Integer.MAX_VALUE - quantity) == 0) {
            throw new InventoryCapacityException(stockState(productId).getName());
        }
        record(productId, orderId, quantity, InventoryMovementReason.ORDER_CANCELLATION);
    }

    public void recordOpeningStock(Product product) {
        record(product.getId(), null, product.getStockQuantity(), InventoryMovementReason.OPENING_BALANCE);
    }

    public void recordStockAdjustment(Product product, int previousStock) {
        record(product.getId(), null, product.getStockQuantity() - previousStock,
                InventoryMovementReason.STOCK_ADJUSTMENT);
    }

    public void recordProductRemoval(Product product) {
        record(product.getId(), null, -product.getStockQuantity(), InventoryMovementReason.PRODUCT_REMOVED);
    }

    private ProductRepository.StockState stockState(Long productId) {
        return productRepository.findStockState(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
    }

    private void validateQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
    }

    private void record(Long productId, Long orderId, int change, InventoryMovementReason reason) {
        Objects.requireNonNull(productId, "Product id is required");
        if (change != 0) {
            movementRepository.save(new InventoryMovement(productId, orderId, change, reason));
        }
    }
}
