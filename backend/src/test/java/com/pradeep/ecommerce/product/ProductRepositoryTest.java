package com.pradeep.ecommerce.product;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@DataJpaTest
class ProductRepositoryTest {

    @Autowired
    private ProductRepository productRepository;

    @Test
    void searchFiltersByNameAndInclusivePriceRangeAndSortsResults() {
        productRepository.save(new Product("Laptop Basic", "Basic laptop",
                new BigDecimal("500.00"), 5));
        productRepository.save(new Product("Laptop Pro", "Pro laptop",
                new BigDecimal("1000.00"), 3));
        productRepository.save(new Product("Phone", "Smart phone",
                new BigDecimal("750.00"), 8));
        productRepository.flush();

        Page<Product> result = productRepository.search("lApToP",
                new BigDecimal("500.00"), new BigDecimal("1000.00"),
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "price")));

        assertEquals(2, result.getTotalElements());
        assertEquals(Arrays.asList("Laptop Pro", "Laptop Basic"), result.getContent().stream()
                .map(Product::getName)
                .collect(Collectors.toList()));
    }

    @Test
    void searchPaginatesResultsAndReportsTotalElements() {
        productRepository.save(new Product("Alpha", null, new BigDecimal("10.00"), 1));
        productRepository.save(new Product("Bravo", null, new BigDecimal("20.00"), 1));
        productRepository.save(new Product("Charlie", null, new BigDecimal("30.00"), 1));
        productRepository.flush();

        Page<Product> result = productRepository.search(null, null, null,
                PageRequest.of(1, 2, Sort.by(Sort.Direction.ASC, "name")));

        assertEquals(3, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        List<String> names = result.getContent().stream()
                .map(Product::getName)
                .collect(Collectors.toList());
        assertEquals(Arrays.asList("Charlie"), names);
    }
}
