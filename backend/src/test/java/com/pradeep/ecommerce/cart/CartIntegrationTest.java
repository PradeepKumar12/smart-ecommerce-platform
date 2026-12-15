package com.pradeep.ecommerce.cart;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.UUID;

import com.pradeep.ecommerce.auth.JwtService;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CartIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private CartRepository cartRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;

    private User owner;
    private User other;
    private Product product;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        String password = passwordEncoder.encode(UUID.randomUUID().toString());
        owner = userRepository.save(new User("Cart", "Owner", "owner-" + suffix + "@example.com",
                password, UserRole.CUSTOMER));
        other = userRepository.save(new User("Cart", "Other", "other-" + suffix + "@example.com",
                password, UserRole.CUSTOMER));
        product = productRepository.save(new Product("Cart product " + suffix, null,
                new BigDecimal("12.50"), 3));
    }

    @Test
    void cartIsScopedToAuthenticatedUserAndCannotBeAccessedThroughAnotherUser() throws Exception {
        mockMvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/cart").header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(owner.getId()))
                .andExpect(jsonPath("$.data.items.length()").value(0));
        assertTrue(cartRepository.findByUserId(owner.getId()).isPresent());

        mockMvc.perform(post("/api/cart/items").header("Authorization", bearer(owner))
                        .contentType("application/json")
                        .content("{\"productId\":" + product.getId() + ",\"quantity\":2}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/cart/items/{productId}", product.getId())
                        .header("Authorization", bearer(other))
                        .contentType("application/json").content("{\"quantity\":1}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/cart/items/{productId}", product.getId())
                        .header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/cart").header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].quantity").value(2));

        mockMvc.perform(post("/api/cart/items").header("Authorization", bearer(other))
                        .contentType("application/json")
                        .content("{\"productId\":" + product.getId() + ",\"quantity\":1,\"userId\":"
                                + owner.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(other.getId()))
                .andExpect(jsonPath("$.data.items[0].quantity").value(1));
        mockMvc.perform(get("/api/cart").header("Authorization", bearer(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].quantity").value(2));
    }

    @Test
    void stockChecksApplyToNewMergedAndUpdatedQuantitiesWithoutChangingCart() throws Exception {
        String auth = bearer(owner);
        String addOne = "{\"productId\":" + product.getId() + ",\"quantity\":1}";
        String addThree = "{\"productId\":" + product.getId() + ",\"quantity\":3}";
        mockMvc.perform(post("/api/cart/items").header("Authorization", auth)
                        .contentType("application/json")
                        .content("{\"productId\":" + product.getId() + ",\"quantity\":4}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/cart/items").header("Authorization", auth)
                        .contentType("application/json").content(addOne))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].subtotal").value(12.50))
                .andExpect(jsonPath("$.data.total").value(12.50));
        mockMvc.perform(post("/api/cart/items").header("Authorization", auth)
                        .contentType("application/json").content(addThree))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "Insufficient stock for " + product.getName() + ": available=3, requested=4"));
        mockMvc.perform(put("/api/cart/items/{productId}", product.getId()).header("Authorization", auth)
                        .contentType("application/json").content("{\"quantity\":4}"))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/cart").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].quantity").value(1));
        mockMvc.perform(post("/api/cart/items").header("Authorization", auth)
                        .contentType("application/json").content(addOne))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].quantity").value(2))
                .andExpect(jsonPath("$.data.items[0].subtotal").value(25.00))
                .andExpect(jsonPath("$.data.total").value(25.00));
        mockMvc.perform(put("/api/cart/items/{productId}", product.getId()).header("Authorization", auth)
                        .contentType("application/json").content("{\"quantity\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(37.50));
        mockMvc.perform(delete("/api/cart/items/{productId}", product.getId())
                        .header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0))
                .andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    void missingAndOutOfStockProductsAreRejected() throws Exception {
        String auth = bearer(owner);
        mockMvc.perform(post("/api/cart/items").header("Authorization", auth)
                        .contentType("application/json")
                        .content("{\"productId\":9223372036854775807,\"quantity\":1}"))
                .andExpect(status().isNotFound());
        product.setStockQuantity(0);
        productRepository.save(product);
        mockMvc.perform(post("/api/cart/items").header("Authorization", auth)
                        .contentType("application/json")
                        .content("{\"productId\":" + product.getId() + ",\"quantity\":1}"))
                .andExpect(status().isConflict());
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user);
    }
}
