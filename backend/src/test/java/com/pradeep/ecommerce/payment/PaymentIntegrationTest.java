package com.pradeep.ecommerce.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pradeep.ecommerce.auth.JwtService;
import com.pradeep.ecommerce.notification.PaymentFailedEvent;
import com.pradeep.ecommerce.notification.PaymentRefundedEvent;
import com.pradeep.ecommerce.notification.PaymentSuccessEvent;
import com.pradeep.ecommerce.order.Order;
import com.pradeep.ecommerce.order.OrderItem;
import com.pradeep.ecommerce.order.OrderRepository;
import com.pradeep.ecommerce.order.OrderStatus;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
class PaymentIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository users;
    @Autowired private ProductRepository products;
    @Autowired private OrderRepository orders;
    @Autowired private PaymentRepository payments;
    @Autowired private JwtService jwtService;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ApplicationEvents events;
    @Autowired private PaymentService paymentService;
    @Autowired private PlatformTransactionManager transactionManager;

    private User buyer;
    private User other;
    private User admin;
    private Product product;
    private Order order;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        buyer = users.save(new User("Buyer", "Test", "buyer-" + suffix + "@example.com",
                UUID.randomUUID().toString(), UserRole.CUSTOMER));
        other = users.save(new User("Other", "Test", "other-" + suffix + "@example.com",
                UUID.randomUUID().toString(), UserRole.CUSTOMER));
        admin = users.save(new User("Admin", "Test", "admin-" + suffix + "@example.com",
                UUID.randomUUID().toString(), UserRole.ADMIN));
        product = products.save(new Product("Product " + suffix, "Test", new BigDecimal("10.00"), 10));
        order = newOrder(buyer);
    }

    @Test
    void successfulPaymentConfirmsOrderAndReplaysOriginalResultPerOrder() throws Exception {
        MvcResult first = initiate(buyer, order.getId(), "shared", "SUCCESS");
        assertEquals(200, first.getResponse().getStatus());
        JsonNode data = data(first);
        assertEquals("SUCCESS", data.path("status").asText());
        assertEquals(0, new BigDecimal("20.00").compareTo(data.path("amount").decimalValue()));
        assertTrue(data.hasNonNull("createdAt"));
        assertTrue(data.hasNonNull("updatedAt"));
        assertEquals(OrderStatus.CONFIRMED, orders.findById(Objects.requireNonNull(order.getId())).orElseThrow().getStatus());

        JsonNode replay = data(initiate(buyer, order.getId(), "shared", "FAILED"));
        assertEquals(data.path("id").asLong(), replay.path("id").asLong());
        assertEquals("SUCCESS", replay.path("status").asText());
        assertEquals(1, events.stream(PaymentSuccessEvent.class).count());
        assertEquals(409, initiate(buyer, order.getId(), "another", "SUCCESS").getResponse().getStatus());

        Order second = newOrder(buyer);
        assertEquals(200, initiate(buyer, second.getId(), "shared", "SUCCESS").getResponse().getStatus());
        assertEquals(2, events.stream(PaymentSuccessEvent.class).count());
    }

    @Test
    void failureRetryAndKeyValidationPreserveOwnershipAndOriginalResults() throws Exception {
        mockMvc.perform(post("/api/payments").header("Authorization", token(buyer))
                        .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                        .content("{\"orderId\":" + order.getId()
                                + ",\"idempotencyKey\":\"legacy\",\"simulationMode\":\"FAILED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FAILED"))
                .andExpect(jsonPath("$.data.failureReason").value("Simulated payment failure"));
        assertEquals(OrderStatus.PENDING, orders.findById(Objects.requireNonNull(order.getId())).orElseThrow().getStatus());
        assertEquals(1, events.stream(PaymentFailedEvent.class).count());
        assertEquals(409, action(admin, order.getId(), "refund", "invalid-refund", null)
                .getResponse().getStatus());
        assertEquals(409, action(buyer, order.getId(), "retry", "legacy",
                "{\"simulationMode\":\"SUCCESS\"}").getResponse().getStatus());

        MvcResult failedRetry = action(buyer, order.getId(), "retry", "retry-1", "{\"simulationMode\":\"FAILED\"}");
        assertEquals("Simulated payment failure", data(failedRetry).path("failureReason").asText());
        assertEquals(data(failedRetry).path("id").asLong(),
                data(action(buyer, order.getId(), "retry", "retry-1",
                        "{\"simulationMode\":\"SUCCESS\"}")).path("id").asLong());
        assertEquals(2, events.stream(PaymentFailedEvent.class).count());
        assertEquals("SUCCESS", data(action(buyer, order.getId(), "retry", "retry-2",
                "{\"simulationMode\":\"SUCCESS\"}")).path("status").asText());
        assertEquals(OrderStatus.CONFIRMED, orders.findById(Objects.requireNonNull(order.getId())).orElseThrow().getStatus());
        assertEquals(409, action(buyer, order.getId(), "retry", "retry-3",
                "{\"simulationMode\":\"SUCCESS\"}").getResponse().getStatus());
        assertEquals(404, initiate(other, order.getId(), "wrong-owner", "SUCCESS").getResponse().getStatus());
        mockMvc.perform(get("/api/payments/{orderId}", order.getId()).header("Authorization", token(other)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/payments").header("Authorization", token(buyer))
                        .header("Idempotency-Key", "header-key").contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                        .content("{\"orderId\":" + order.getId()
                                + ",\"idempotencyKey\":\"different\",\"simulationMode\":\"SUCCESS\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/payments").header("Authorization", token(buyer))
                        .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                        .content("{\"orderId\":" + order.getId() + ",\"simulationMode\":\"SUCCESS\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refundsRequireAdminAndAreIdempotentAndTraceable() throws Exception {
        assertEquals(200, initiate(buyer, order.getId(), "pay", "SUCCESS").getResponse().getStatus());
        assertEquals(403, action(buyer, order.getId(), "refund", "refund-1", null).getResponse().getStatus());
        MvcResult refund = action(admin, order.getId(), "refund", "refund-1", null);
        assertEquals(200, refund.getResponse().getStatus());
        assertEquals("REFUNDED", data(refund).path("status").asText());
        assertEquals(0, new BigDecimal("20.00").compareTo(data(refund).path("amount").decimalValue()));
        assertEquals(data(refund).path("id").asLong(),
                data(action(admin, order.getId(), "refund", "refund-1", null)).path("id").asLong());
        assertEquals(409, action(admin, order.getId(), "refund", "refund-2", null).getResponse().getStatus());
        PaymentRefundedEvent event = events.stream(PaymentRefundedEvent.class).findFirst().orElseThrow();
        assertEquals(buyer.getEmail(), event.getRecipientEmail());
        assertEquals(1, events.stream(PaymentRefundedEvent.class).count());
        assertEquals("REFUNDED", payments.findFirstByOrder_IdOrderByIdDesc(order.getId()).orElseThrow()
                .getStatus().name());
    }

    @Test
    void cancelledOrdersCannotBePaidButOriginalFailureCanBeReplayed() throws Exception {
        MvcResult failure = initiate(buyer, order.getId(), "before-cancel", "FAILED");
        order.setStatus(OrderStatus.CANCELLED);
        orders.saveAndFlush(order);
        assertEquals(409, initiate(buyer, order.getId(), "after-cancel", "SUCCESS").getResponse().getStatus());
        assertEquals(409, action(buyer, order.getId(), "retry", "retry-cancelled",
                "{\"simulationMode\":\"SUCCESS\"}").getResponse().getStatus());
        assertEquals(data(failure).path("id").asLong(),
                data(initiate(buyer, order.getId(), "before-cancel", "FAILED")).path("id").asLong());
    }

    @Test
    void paymentAndOrderConfirmationRollBackTogether() {
        PaymentRequest request = new PaymentRequest();
        request.setOrderId(order.getId());
        request.setIdempotencyKey("rolled-back");
        request.setSimulationMode(SimulationMode.SUCCESS);
        new TransactionTemplate(Objects.requireNonNull(transactionManager)).executeWithoutResult(transaction -> {
            paymentService.initiate(() -> buyer.getEmail(), request);
            transaction.setRollbackOnly();
        });
        assertTrue(payments.findByOrder_IdAndIdempotencyKey(order.getId(), "rolled-back").isEmpty());
        assertEquals(OrderStatus.PENDING, orders.findById(Objects.requireNonNull(order.getId())).orElseThrow().getStatus());
    }

    @Test
    void concurrentRequestsWithSameKeyCreateOnlyOnePayment() throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<MvcResult> first = executor.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return initiate(buyer, order.getId(), "concurrent", "SUCCESS");
            });
            Future<MvcResult> second = executor.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return initiate(buyer, order.getId(), "concurrent", "SUCCESS");
            });
            MvcResult result1 = first.get(30, TimeUnit.SECONDS);
            MvcResult result2 = second.get(30, TimeUnit.SECONDS);
            assertEquals(200, result1.getResponse().getStatus());
            assertEquals(200, result2.getResponse().getStatus());
            assertEquals(data(result1).path("id").asLong(), data(result2).path("id").asLong());
        } finally {
            executor.shutdownNow();
        }
    }

    private Order newOrder(User user) {
        Order newOrder = new Order(user);
        newOrder.addItem(new OrderItem(product, 2));
        return orders.saveAndFlush(newOrder);
    }

    private String token(User user) {
        return "Bearer " + jwtService.generateToken(user);
    }

    private MvcResult initiate(User user, long orderId, String key, String mode) throws Exception {
        return mockMvc.perform(post("/api/payments").header("Authorization", token(user))
                        .header("Idempotency-Key", key).contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                        .content("{\"orderId\":" + orderId + ",\"simulationMode\":\"" + mode + "\"}"))
                .andReturn();
    }

    private MvcResult action(User user, long orderId, String operation, String key, String body) throws Exception {
        org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request =
                post("/api/payments/{orderId}/{operation}", orderId, operation)
                        .header("Authorization", token(user)).header("Idempotency-Key", key);
        if (body != null) {
            request.contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON)).content(body);
        }
        return mockMvc.perform(request).andReturn();
    }

    private JsonNode data(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }
}
