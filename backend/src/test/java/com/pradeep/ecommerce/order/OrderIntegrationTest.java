package com.pradeep.ecommerce.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.security.Principal;
import java.sql.Timestamp;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.StreamSupport;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pradeep.ecommerce.auth.JwtService;
import com.pradeep.ecommerce.exception.InsufficientStockException;
import com.pradeep.ecommerce.exception.InvalidOrderStatusTransitionException;
import com.pradeep.ecommerce.inventory.InventoryService;
import com.pradeep.ecommerce.inventory.InventoryMovementRepository;
import com.pradeep.ecommerce.product.Product;
import com.pradeep.ecommerce.product.ProductRepository;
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
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class OrderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private OrderService orderService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private InventoryMovementRepository movementRepository;
    @SpyBean
    private InventoryService inventoryService;

    private User owner;
    private User other;
    private User administrator;
    private Product product;
    private Product secondProduct;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        String password = passwordEncoder.encode(UUID.randomUUID().toString());
        owner = userRepository.save(new User("Order", "Owner", "owner-" + suffix + "@example.com",
                password, UserRole.CUSTOMER));
        other = userRepository.save(new User("Order", "Other", "other-" + suffix + "@example.com",
                password, UserRole.CUSTOMER));
        administrator = userRepository.save(new User("Order", "Admin", "admin-" + suffix + "@example.com",
                password, UserRole.ADMIN));
        product = productRepository.save(new Product("First " + suffix, null, new BigDecimal("12.50"), 10));
        secondProduct = productRepository.save(new Product("Second " + suffix, null, new BigDecimal("5.25"), 10));
    }

    @Test
    void checkoutSnapshotsCurrentPricesAndHistoryIsOwnedAndNewestFirst() throws Exception {
        mockMvc.perform(post("/api/orders/checkout").header("Authorization", bearer(owner)))
                .andExpect(status().isBadRequest());
        addToCart(owner, product, 2);
        addToCart(owner, secondProduct, 1);
        product.setName("At checkout " + product.getId());
        product.setPrice(new BigDecimal("20.00"));
        productRepository.save(product);

        long firstOrder = checkout(owner);
        mockMvc.perform(get("/api/cart").header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));
        assertEquals(8, stock(product));

        product.setName("Changed after checkout " + product.getId());
        product.setPrice(new BigDecimal("99.00"));
        productRepository.save(product);
        String details = mockMvc.perform(get("/api/orders/{id}", firstOrder).header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.totalAmount").value(45.25))
                .andReturn().getResponse().getContentAsString();
        JsonNode items = objectMapper.readTree(details).path("data").path("items");
        JsonNode snapshot = StreamSupport.stream(items.spliterator(), false)
                .filter(item -> item.path("productId").asLong() == product.getId())
                .findFirst().orElseThrow();
        assertEquals("At checkout " + product.getId(), snapshot.path("productName").asText());
        assertEquals(0, new BigDecimal("20.00").compareTo(snapshot.path("unitPrice").decimalValue()));
        assertEquals(2, snapshot.path("quantity").asInt());
        assertEquals(0, new BigDecimal("40.00").compareTo(snapshot.path("subtotal").decimalValue()));
        mockMvc.perform(get("/api/orders/{id}", firstOrder).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/orders").header("Authorization", bearer(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        addToCart(owner, secondProduct, 1);
        long secondOrder = checkout(owner);
        jdbcTemplate.update("UPDATE orders SET created_at = ? WHERE id = ?",
                Timestamp.valueOf("2000-01-01 00:00:00"), firstOrder);
        mockMvc.perform(get("/api/orders").header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(secondOrder))
                .andExpect(jsonPath("$.data[1].id").value(firstOrder));
    }

    @Test
    void checkoutRollsBackEarlierStockDeductionWhenLaterItemFails() throws Exception {
        addToCart(owner, product, 2);
        addToCart(owner, secondProduct, 1);
        AtomicInteger calls = new AtomicInteger();
        doAnswer(invocation -> {
            if (calls.incrementAndGet() == 1) {
                return invocation.callRealMethod();
            }
            throw new InsufficientStockException("Unavailable", 0, 1);
        }).when(inventoryService).deduct(anyLong(), anyInt(), anyLong());

        mockMvc.perform(post("/api/orders/checkout").header("Authorization", bearer(owner)))
                .andExpect(status().isConflict());
        assertEquals(2, calls.get());
        assertEquals(10, stock(product));
        assertEquals(10, stock(secondProduct));
        assertEquals(0, movementRepository.findByProductIdOrderByIdAsc(product.getId()).size());
        assertEquals(0, movementRepository.findByProductIdOrderByIdAsc(secondProduct.getId()).size());
        mockMvc.perform(get("/api/cart").header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(2));
        mockMvc.perform(get("/api/orders").header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void onlyPermittedTransitionsSucceedAndOwnersCanCancelConfirmedOrders() throws Exception {
        addToCart(owner, product, 2);
        long orderId = checkout(owner);
        changeStatus(other, orderId, OrderStatus.CANCELLED).andExpect(status().isNotFound());
        changeStatus(owner, orderId, OrderStatus.CONFIRMED).andExpect(status().isConflict());
        changeStatus(administrator, orderId, OrderStatus.PENDING).andExpect(status().isConflict());
        changeStatus(administrator, orderId, OrderStatus.SHIPPED).andExpect(status().isConflict());
        changeStatus(administrator, orderId, OrderStatus.CONFIRMED).andExpect(status().isOk());
        changeStatus(owner, orderId, OrderStatus.CANCELLED)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
        changeStatus(owner, orderId, OrderStatus.CANCELLED).andExpect(status().isConflict());
        assertEquals(10, stock(product));

        addToCart(owner, product, 1);
        long delivered = checkout(owner);
        changeStatus(administrator, delivered, OrderStatus.CONFIRMED).andExpect(status().isOk());
        changeStatus(administrator, delivered, OrderStatus.SHIPPED).andExpect(status().isOk());
        changeStatus(owner, delivered, OrderStatus.CANCELLED).andExpect(status().isConflict());
        changeStatus(administrator, delivered, OrderStatus.DELIVERED).andExpect(status().isOk());
        changeStatus(administrator, delivered, OrderStatus.CANCELLED).andExpect(status().isConflict());
        changeStatus(administrator, delivered, OrderStatus.DELIVERED).andExpect(status().isConflict());
    }

    @Test
    void concurrentCancellationsRestoreStockOnlyOnce() throws Exception {
        addToCart(owner, product, 2);
        long orderId = checkout(owner);
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() -> cancelAtBarrier(orderId, barrier));
            Future<Boolean> second = executor.submit(() -> cancelAtBarrier(orderId, barrier));
            assertNotEquals(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS));
        } finally {
            executor.shutdownNow();
        }
        assertEquals(10, stock(product));
        assertEquals(OrderStatus.CANCELLED, orderRepository.findById(orderId).orElseThrow().getStatus());
    }

    private boolean cancelAtBarrier(long orderId, CyclicBarrier barrier) throws Exception {
        barrier.await(10, TimeUnit.SECONDS);
        OrderStatusRequest request = new OrderStatusRequest();
        request.setStatus(OrderStatus.CANCELLED);
        Principal principal = owner::getEmail;
        try {
            orderService.updateStatus(principal, orderId, request);
            return true;
        } catch (InvalidOrderStatusTransitionException expected) {
            return false;
        }
    }

    private void addToCart(User user, Product item, int quantity) throws Exception {
        mockMvc.perform(post("/api/cart/items").header("Authorization", bearer(user))
                        .contentType("application/json")
                        .content("{\"productId\":" + item.getId() + ",\"quantity\":" + quantity + "}"))
                .andExpect(status().isOk());
    }

    private long checkout(User user) throws Exception {
        String response = mockMvc.perform(post("/api/orders/checkout").header("Authorization", bearer(user)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private ResultActions changeStatus(User user, long orderId, OrderStatus status) throws Exception {
        return mockMvc.perform(put("/api/orders/{id}/status", orderId)
                .header("Authorization", bearer(user))
                .contentType("application/json")
                .content("{\"status\":\"" + status.name() + "\"}"));
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user);
    }

    private int stock(Product item) {
        return productRepository.findById(Objects.requireNonNull(item.getId()))
                .orElseThrow().getStockQuantity();
    }
}
