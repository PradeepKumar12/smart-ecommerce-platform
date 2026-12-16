package com.pradeep.ecommerce.product;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import com.pradeep.ecommerce.exception.DuplicateProductException;
import com.pradeep.ecommerce.exception.ProductNotFoundException;
import com.pradeep.ecommerce.inventory.InventoryService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final InventoryService inventoryService;

    public ProductService(ProductRepository productRepository, ProductMapper productMapper,
                          InventoryService inventoryService) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.inventoryService = inventoryService;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        String name = request.getName().trim();
        if (productRepository.existsByName(name)) {
            throw new DuplicateProductException(name);
        }

        Product product = productMapper.toEntity(request);
        Product saved = productRepository.save(product);
        inventoryService.recordOpeningStock(saved);
        return productMapper.toResponse(saved);
    }

    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
                .filter(product -> Boolean.TRUE.equals(product.getActive()))
                .map(productMapper::toResponse)
                .collect(Collectors.toList());
    }

    public ProductSearchResponse search(String name, BigDecimal minPrice, BigDecimal maxPrice,
                                        int page, int size, String sortBy, String sortDirection) {
        if (page < 0) {
            throw new InvalidProductSearchException("Page must be zero or greater");
        }
        if (size < 1 || size > 100) {
            throw new InvalidProductSearchException("Page size must be between 1 and 100");
        }
        if (name != null && name.trim().length() > 150) {
            throw new InvalidProductSearchException("Search name must not exceed 150 characters");
        }
        if (minPrice != null && minPrice.signum() < 0) {
            throw new InvalidProductSearchException("Minimum price must be zero or greater");
        }
        if (maxPrice != null && maxPrice.signum() < 0) {
            throw new InvalidProductSearchException("Maximum price must be zero or greater");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new InvalidProductSearchException("Minimum price must not exceed maximum price");
        }
        if (!"name".equals(sortBy) && !"price".equals(sortBy) && !"createdAt".equals(sortBy)) {
            throw new InvalidProductSearchException("Sort field must be name, price, or createdAt");
        }

        Sort.Direction direction;
        try {
            direction = Sort.Direction.fromString(sortDirection);
        } catch (IllegalArgumentException exception) {
            throw new InvalidProductSearchException("Sort direction must be asc or desc");
        }

        String normalizedName = name == null || name.trim().isEmpty() ? null : name.trim();
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(direction, sortBy).and(Sort.by(Sort.Direction.ASC, "id")));
        Page<ProductResponse> results = productRepository
                .search(normalizedName, minPrice, maxPrice, pageable)
                .map(productMapper::toResponse);

        return new ProductSearchResponse(results.getContent(), results.getNumber(), results.getSize(),
                results.getTotalElements(), results.getTotalPages(), results.isFirst(), results.isLast());
    }

    public ProductResponse findById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        if (Boolean.FALSE.equals(product.getActive())) {
            throw new ProductNotFoundException(id);
        }
        return productMapper.toResponse(product);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        String name = request.getName().trim();
        if (productRepository.existsByNameAndIdNot(name, id)) {
            throw new DuplicateProductException(name);
        }

        int previousStock = product.getStockQuantity();
        productMapper.updateEntity(product, request);
        inventoryService.recordStockAdjustment(product, previousStock);
        return productMapper.toResponse(productRepository.save(product));
    }

    @Transactional
    public void delete(Long id) {
        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        inventoryService.recordProductRemoval(product);
        productRepository.delete(product);
    }
}
