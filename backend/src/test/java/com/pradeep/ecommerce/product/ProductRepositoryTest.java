package com.pradeep.ecommerce.product;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import com.pradeep.ecommerce.order.Order;
import com.pradeep.ecommerce.order.OrderItem;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@DataJpaTest
class ProductRepositoryTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void persistsExpandedFieldsAndOrderItemNameSnapshot() {
        String name = "N".repeat(150);
        String description = "D".repeat(1000);
        Product product = productRepository.saveAndFlush(new Product(name, description, new BigDecimal("0.01"), 1));
        User user = entityManager.persistAndFlush(
                new User("Test", "User", "snapshot@example.com", "test-hash", UserRole.CUSTOMER));
        Order order = new Order(user);
        order.addItem(new OrderItem(product, 1));
        entityManager.persistAndFlush(order);
        Long orderId = order.getId();
        entityManager.clear();

        assertEquals(description, productRepository.findById(Objects.requireNonNull(product.getId()))
                .orElseThrow().getDescription());
        assertEquals(name, entityManager.find(Order.class, orderId).getItems().get(0).getProductName());
        assertEquals(1, productRepository.search(name, null, null, PageRequest.of(0, 10)).getTotalElements());
    }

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

    @Test
    void searchTreatsLikeWildcardsAndEscapeCharacterAsLiteralNameText() {
        productRepository.save(new Product("Sale 100%_ off!", null, new BigDecimal("10.00"), 1));
        productRepository.save(new Product("Sale 100XX off", null, new BigDecimal("10.00"), 1));
        productRepository.flush();

        assertEquals(1, productRepository.search("100%_", null, null, PageRequest.of(0, 10))
                .getTotalElements());
        assertEquals(1, productRepository.search("off!", null, null, PageRequest.of(0, 10))
                .getTotalElements());
        assertEquals(0, productRepository.search("100%X", null, null, PageRequest.of(0, 10))
                .getTotalElements());
    }
}
