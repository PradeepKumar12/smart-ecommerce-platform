package com.pradeep.ecommerce.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.pradeep.ecommerce.exception.InsufficientStockException;
import com.pradeep.ecommerce.exception.InventoryCapacityException;
import com.pradeep.ecommerce.exception.ProductNotFoundException;
import com.pradeep.ecommerce.product.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private InventoryMovementRepository movementRepository;

    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(productRepository, movementRepository);
    }

    @Test
    void deductReducesStock() {
        when(productRepository.deductStockIfAvailable(1L, 2)).thenReturn(1);
        inventoryService.deduct(1L, 2, 7L);
        ArgumentCaptor<InventoryMovement> movement = ArgumentCaptor.forClass(InventoryMovement.class);
        verify(movementRepository).save(movement.capture());
        assertEquals(1L, movement.getValue().getProductId());
        assertEquals(7L, movement.getValue().getOrderId());
        assertEquals(-2, movement.getValue().getQuantityChange());
        assertEquals(InventoryMovementReason.ORDER_CHECKOUT, movement.getValue().getReason());
    }

    @Test
    void deductRejectsOverselling() {
        ProductRepository.StockState product = mock(ProductRepository.StockState.class);
        when(product.getName()).thenReturn("Laptop");
        when(product.getStockQuantity()).thenReturn(1);
        when(productRepository.findStockState(1L)).thenReturn(Optional.of(product));
        InsufficientStockException error = assertThrows(
                InsufficientStockException.class,
                () -> inventoryService.deduct(1L, 2, 7L));
        assertTrue(error.getMessage().contains("Laptop"));
        verifyNoInteractions(movementRepository);
    }

    @Test
    void restoreIncreasesStock() {
        when(productRepository.restoreStockWithinCapacity(1L, 2, Integer.MAX_VALUE - 2)).thenReturn(1);
        inventoryService.restore(1L, 2, 7L);
        ArgumentCaptor<InventoryMovement> movement = ArgumentCaptor.forClass(InventoryMovement.class);
        verify(movementRepository).save(movement.capture());
        assertEquals(2, movement.getValue().getQuantityChange());
        assertEquals(7L, movement.getValue().getOrderId());
        assertEquals(InventoryMovementReason.ORDER_CANCELLATION, movement.getValue().getReason());
    }

    @Test
    void deductRejectsZeroQuantity() {
        assertThrows(
                IllegalArgumentException.class,
                () -> inventoryService.deduct(1L, 0, 7L));
        verify(productRepository, never()).deductStockIfAvailable(1L, 0);
    }

    @Test
    void restoreRejectsIntegerOverflow() {
        ProductRepository.StockState product = mock(ProductRepository.StockState.class);
        when(product.getName()).thenReturn("Laptop");
        when(productRepository.findStockState(1L)).thenReturn(Optional.of(product));
        assertThrows(InventoryCapacityException.class, () -> inventoryService.restore(1L, 1, 7L));
        verifyNoInteractions(movementRepository);
    }

    @Test
    void deductReportsMissingProduct() {
        when(productRepository.findStockState(1L)).thenReturn(Optional.empty());
        assertThrows(ProductNotFoundException.class, () -> inventoryService.deduct(1L, 1, 7L));
        verifyNoInteractions(movementRepository);
    }
}
