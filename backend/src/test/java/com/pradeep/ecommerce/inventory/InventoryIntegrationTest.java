package com.pradeep.ecommerce.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pradeep.ecommerce.auth.JwtService;
import com.pradeep.ecommerce.product.Product;
import com.pradeep.ecommerce.product.ProductRepository;
import com.pradeep.ecommerce.product.ProductRequest;
import com.pradeep.ecommerce.product.ProductService;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import com.pradeep.ecommerce.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class InventoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ProductService productService;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private InventoryMovementRepository movementRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @SpyBean
    private InventoryService inventoryService;

    private User firstBuyer;
    private User secondBuyer;
    private String suffix;

    @BeforeEach
    void setUp() {
        suffix = UUID.randomUUID().toString();
        String password = passwordEncoder.encode(UUID.randomUUID().toString());
        firstBuyer = userRepository.save(new User("First", "Buyer", "first-" + suffix + "@example.com",
                password, UserRole.CUSTOMER));
        secondBuyer = userRepository.save(new User("Second", "Buyer", "second-" + suffix + "@example.com",
                password, UserRole.CUSTOMER));
    }

    @Test
    void concurrentCheckoutsCannotBothBuyTheLastUnit() throws Exception {
        Product product = createProduct(1);
        addToCart(firstBuyer, product, 1);
        addToCart(secondBuyer, product, 1);
        CyclicBarrier barrier = new CyclicBarrier(2);
        doAnswer(invocation -> {
            barrier.await(10, TimeUnit.SECONDS);
            return invocation.callRealMethod();
        }).when(inventoryService).deduct(anyLong(), anyInt(), anyLong());

        ExecutorService executor = Executors.newFixedThreadPool(2);
        MvcResult first;
        MvcResult second;
        try {
            Future<MvcResult> firstResult = executor.submit(() -> checkout(firstBuyer));
            Future<MvcResult> secondResult = executor.submit(() -> checkout(secondBuyer));
            first = firstResult.get(30, TimeUnit.SECONDS);
            second = secondResult.get(30, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }

        int firstStatus = first.getResponse().getStatus();
        int secondStatus = second.getResponse().getStatus();
        assertTrue((firstStatus == 201 && secondStatus == 409)
                || (firstStatus == 409 && secondStatus == 201));
        MvcResult success = firstStatus == 201 ? first : second;
        MvcResult failure = firstStatus == 409 ? first : second;
        assertTrue(failure.getResponse().getContentAsString().contains(product.getName()));
        assertEquals(0, stock(product));
        Integer orders = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE user_id IN (?, ?)", Integer.class,
                firstBuyer.getId(), secondBuyer.getId());
        assertEquals(1, orders);
        long orderId = objectMapper.readTree(success.getResponse().getContentAsString())
                .path("data").path("id").asLong();
        List<InventoryMovement> movements = movementRepository.findByProductIdOrderByIdAsc(product.getId());
        assertEquals(2, movements.size());
        assertMovement(movements.get(0), 1, InventoryMovementReason.OPENING_BALANCE, null);
        assertMovement(movements.get(1), -1, InventoryMovementReason.ORDER_CHECKOUT, orderId);
    }

    @Test
    void cancellationRestoresStockAndAddsOneMovement() throws Exception {
        Product product = createProduct(3);
        addToCart(firstBuyer, product, 2);
        MvcResult checkout = checkout(firstBuyer);
        assertEquals(201, checkout.getResponse().getStatus());
        long orderId = objectMapper.readTree(checkout.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        cancel(firstBuyer, orderId).andExpect(status().isOk());
        cancel(firstBuyer, orderId).andExpect(status().isConflict());
        assertEquals(3, stock(product));
        List<InventoryMovement> movements = movementRepository.findByProductIdOrderByIdAsc(product.getId());
        assertEquals(3, movements.size());
        assertMovement(movements.get(0), 3, InventoryMovementReason.OPENING_BALANCE, null);
        assertMovement(movements.get(1), -2, InventoryMovementReason.ORDER_CHECKOUT, orderId);
        assertMovement(movements.get(2), 2, InventoryMovementReason.ORDER_CANCELLATION, orderId);
    }

    @Test
    void overlappingCartsDeductProductsInAConsistentOrder() throws Exception {
        Product firstProduct = createProduct(2);
        Product secondProduct = createProduct(2);
        addToCart(firstBuyer, firstProduct, 1);
        addToCart(firstBuyer, secondProduct, 1);
        addToCart(secondBuyer, secondProduct, 1);
        addToCart(secondBuyer, firstProduct, 1);
        CyclicBarrier barrier = new CyclicBarrier(2);
        CountDownLatch firstLocks = new CountDownLatch(2);
        ThreadLocal<Boolean> firstCall = ThreadLocal.withInitial(() -> true);
        doAnswer(invocation -> {
            if (firstCall.get()) {
                firstCall.set(false);
                barrier.await(10, TimeUnit.SECONDS);
                Object result = invocation.callRealMethod();
                firstLocks.countDown();
                // The second lock cannot be acquired yet when both requests use the same order.
                firstLocks.await(1, TimeUnit.SECONDS);
                return result;
            }
            return invocation.callRealMethod();
        }).when(inventoryService).deduct(anyLong(), anyInt(), anyLong());

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<MvcResult> first = executor.submit(() -> checkout(firstBuyer));
            Future<MvcResult> second = executor.submit(() -> checkout(secondBuyer));
            assertEquals(201, first.get(30, TimeUnit.SECONDS).getResponse().getStatus());
            assertEquals(201, second.get(30, TimeUnit.SECONDS).getResponse().getStatus());
        } finally {
            executor.shutdownNow();
        }
        assertEquals(0, stock(firstProduct));
        assertEquals(0, stock(secondProduct));
        assertEquals(3, movementRepository.findByProductIdOrderByIdAsc(firstProduct.getId()).size());
        assertEquals(3, movementRepository.findByProductIdOrderByIdAsc(secondProduct.getId()).size());
    }

    @Test
    void catalogStockChangesAndRemovalRemainAuditable() {
        Product product = createProduct(5);
        productService.update(product.getId(), request(product.getName(), 8));
        productService.update(product.getId(), request(product.getName(), 2));
        productService.update(product.getId(), request(product.getName(), 2));
        productService.delete(product.getId());

        assertFalse(productRepository.findById(Objects.requireNonNull(product.getId())).isPresent());
        List<InventoryMovement> movements = movementRepository.findByProductIdOrderByIdAsc(product.getId());
        assertEquals(4, movements.size());
        assertMovement(movements.get(0), 5, InventoryMovementReason.OPENING_BALANCE, null);
        assertMovement(movements.get(1), 3, InventoryMovementReason.STOCK_ADJUSTMENT, null);
        assertMovement(movements.get(2), -6, InventoryMovementReason.STOCK_ADJUSTMENT, null);
        assertMovement(movements.get(3), -2, InventoryMovementReason.PRODUCT_REMOVED, null);
    }

    @Test
    void cancellationCannotOverflowStockCapacity() throws Exception {
        Product product = createProduct(Integer.MAX_VALUE);
        addToCart(firstBuyer, product, 1);
        MvcResult checkout = checkout(firstBuyer);
        assertEquals(201, checkout.getResponse().getStatus());
        long orderId = objectMapper.readTree(checkout.getResponse().getContentAsString())
                .path("data").path("id").asLong();
        productService.update(product.getId(), request(product.getName(), Integer.MAX_VALUE));

        cancel(firstBuyer, orderId).andExpect(status().isConflict());
        assertEquals(Integer.MAX_VALUE, stock(product));
        List<InventoryMovement> movements = movementRepository.findByProductIdOrderByIdAsc(product.getId());
        assertEquals(3, movements.size());
        assertEquals(InventoryMovementReason.STOCK_ADJUSTMENT, movements.get(2).getReason());
        assertEquals("PENDING", jdbcTemplate.queryForObject(
                "SELECT status FROM orders WHERE id = ?", String.class, orderId));
    }

    private Product createProduct(int quantity) {
        Long id = productService.create(request("Inventory " + UUID.randomUUID(), quantity)).getId();
        return productRepository.findById(Objects.requireNonNull(id)).orElseThrow();
    }

    private ProductRequest request(String name, int quantity) {
        ProductRequest request = new ProductRequest();
        request.setName(name);
        request.setPrice(new BigDecimal("10.00"));
        request.setStockQuantity(quantity);
        return request;
    }

    private void addToCart(User user, Product product, int quantity) throws Exception {
        mockMvc.perform(post("/api/cart/items").header("Authorization", bearer(user))
                        .contentType("application/json")
                        .content("{\"productId\":" + product.getId() + ",\"quantity\":" + quantity + "}"))
                .andExpect(status().isOk());
    }

    private MvcResult checkout(User user) throws Exception {
        return mockMvc.perform(post("/api/orders/checkout").header("Authorization", bearer(user)))
                .andReturn();
    }

    private org.springframework.test.web.servlet.ResultActions cancel(User user, long orderId) throws Exception {
        return mockMvc.perform(put("/api/orders/{id}/status", orderId)
                .header("Authorization", bearer(user)).contentType("application/json")
                .content("{\"status\":\"CANCELLED\"}"));
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user);
    }

    private int stock(Product product) {
        return productRepository.findById(Objects.requireNonNull(product.getId()))
                .orElseThrow().getStockQuantity();
    }

    private void assertMovement(InventoryMovement movement, int change,
                                InventoryMovementReason reason, Long orderId) {
        assertEquals(change, movement.getQuantityChange());
        assertEquals(reason, movement.getReason());
        if (orderId == null) {
            assertNull(movement.getOrderId());
        } else {
            assertEquals(orderId, movement.getOrderId());
        }
    }
}
