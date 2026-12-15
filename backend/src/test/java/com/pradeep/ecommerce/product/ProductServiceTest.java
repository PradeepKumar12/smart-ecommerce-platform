package com.pradeep.ecommerce.product;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import com.pradeep.ecommerce.exception.DuplicateProductException;
import com.pradeep.ecommerce.exception.ProductNotFoundException;
import com.pradeep.ecommerce.inventory.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private InventoryService inventoryService;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository, productMapper, inventoryService);
    }

    @Test
    void createReturnsProductResponse() {
        ProductRequest request = request("Laptop", "Office laptop", "999.99", 10);
        Product product = new Product("Laptop", "Office laptop", new BigDecimal("999.99"), 10);
        ProductResponse response = new ProductResponse(
                1L, "Laptop", "Office laptop", new BigDecimal("999.99"), 10,
                LocalDateTime.now(), LocalDateTime.now());

        when(productRepository.existsByName("Laptop")).thenReturn(false);
        when(productMapper.toEntity(request)).thenReturn(product);
        when(productRepository.save(product)).thenReturn(product);
        when(productMapper.toResponse(product)).thenReturn(response);

        ProductResponse result = productService.create(request);

        assertEquals(1L, result.getId());
        assertEquals("Laptop", result.getName());
    }

    @Test
    void createRejectsDuplicateName() {
        ProductRequest request = request("Laptop", "Another laptop", "500.00", 5);
        when(productRepository.existsByName("Laptop")).thenReturn(true);

        assertThrows(DuplicateProductException.class, () -> productService.create(request));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void findByIdReturnsNotFoundException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.findById(99L));
    }

    @Test
    void searchRejectsInvertedPriceRangeBeforeQueryingRepository() {
        assertThrows(InvalidProductSearchException.class,
                () -> productService.search(null, new BigDecimal("20"), new BigDecimal("10"),
                        0, 10, "name", "asc"));

        verify(productRepository, never()).search(any(), any(), any(), any());
    }

    @Test
    void searchRejectsUnsupportedSortField() {
        assertThrows(InvalidProductSearchException.class,
                () -> productService.search(null, null, null, 0, 10, "stockQuantity", "asc"));

        verify(productRepository, never()).search(any(), any(), any(), any());
    }

    @Test
    void searchAllowsFullProductNameButRejectsLongerInput() {
        String name = "N".repeat(150);
        when(productRepository.search(eq(name), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(Page.empty());

        productService.search(name, null, null, 0, 10, "name", "asc");
        assertThrows(InvalidProductSearchException.class,
                () -> productService.search(name + "N", null, null, 0, 10, "name", "asc"));
        verify(productRepository).search(eq(name), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void updateRejectsDuplicateNameUsedByAnotherProduct() {
        ProductRequest request = request("Phone", "Updated", "700.00", 4);
        Product product = new Product("Laptop", "Old", new BigDecimal("500.00"), 2);
        when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(product));
        when(productRepository.existsByNameAndIdNot("Phone", 1L)).thenReturn(true);

        assertThrows(DuplicateProductException.class, () -> productService.update(1L, request));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void deleteRejectsMissingProduct() {
        when(productRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.delete(99L));
        verify(productRepository, never()).delete(any(Product.class));
    }

    private ProductRequest request(String name, String description, String price, int stockQuantity) {
        ProductRequest request = new ProductRequest();
        request.setName(name);
        request.setDescription(description);
        request.setPrice(new BigDecimal(price));
        request.setStockQuantity(stockQuantity);
        return request;
    }
}
