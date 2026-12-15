package com.pradeep.ecommerce.inventory;

import com.pradeep.ecommerce.exception.InsufficientStockException;
import com.pradeep.ecommerce.exception.ProductNotFoundException;
import com.pradeep.ecommerce.product.Product;
import com.pradeep.ecommerce.product.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final ProductRepository productRepository;

    public InventoryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public void deduct(Long productId, int quantity) {
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        if (product.getStockQuantity() < quantity) {
            throw new InsufficientStockException(
                    product.getName(),
                    product.getStockQuantity(),
                    quantity);
        }
        product.setStockQuantity(product.getStockQuantity() - quantity);
        productRepository.save(product);
    }

    @Transactional
    public void restore(Long productId, int quantity) {
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        product.setStockQuantity(product.getStockQuantity() + quantity);
        productRepository.save(product);
    }
}
