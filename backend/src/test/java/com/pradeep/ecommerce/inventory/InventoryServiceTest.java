package com.pradeep.ecommerce.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import com.pradeep.ecommerce.exception.InsufficientStockException;
import com.pradeep.ecommerce.product.Product;
import com.pradeep.ecommerce.product.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductRepository productRepository;

    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(productRepository);
    }

    @Test
    void deductReducesStock() {
        Product product = new Product("Laptop", "Office", new BigDecimal("999.99"), 5);
        when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));

        inventoryService.deduct(1L, 2);

        assertEquals(3, product.getStockQuantity());
        verify(productRepository).save(product);
    }

    @Test
    void deductRejectsOverselling() {
        Product product = new Product("Laptop", "Office", new BigDecimal("999.99"), 1);
        when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));

        assertThrows(
                InsufficientStockException.class,
                () -> inventoryService.deduct(1L, 2));
        assertEquals(1, product.getStockQuantity());
    }

    @Test
    void restoreIncreasesStock() {
        Product product = new Product("Laptop", "Office", new BigDecimal("999.99"), 3);
        when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));

        inventoryService.restore(1L, 2);

        assertEquals(5, product.getStockQuantity());
        verify(productRepository).save(product);
    }

    @Test
    void deductRejectsZeroQuantity() {
        Product product = new Product("Laptop", "Office", new BigDecimal("999.99"), 3);
        when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));

        assertThrows(
                IllegalArgumentException.class,
                () -> inventoryService.deduct(1L, 0));
    }
}
