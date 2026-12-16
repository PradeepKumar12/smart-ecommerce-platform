package com.pradeep.ecommerce.admin;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.pradeep.ecommerce.auth.JwtService;
import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import com.pradeep.ecommerce.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AdminIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User customer;
    private User seller;
    private User admin;

    @BeforeEach
    void createUsers() {
        String suffix = UUID.randomUUID().toString();
        String password = passwordEncoder.encode("Password123");
        customer = userRepository.save(new User(
                "Test", "Customer", "admin-customer-" + suffix + "@example.com",
                password, UserRole.CUSTOMER));
        seller = userRepository.save(new User(
                "Test", "Seller", "admin-seller-" + suffix + "@example.com",
                password, UserRole.SELLER));
        admin = userRepository.save(new User(
                "Test", "Admin", "admin-role-" + suffix + "@example.com",
                password, UserRole.ADMIN));
    }

    @Test
    void anonymousCustomerAndSellerCannotUseAdminApi() throws Exception {
        mockMvc.perform(get("/api/admin/customers"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/customers")
                        .header("Authorization", bearer(customer)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/customers")
                        .header("Authorization", bearer(seller)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/customers")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void customerCanBeDisabledAndCannotLogIn() throws Exception {
        mockMvc.perform(put("/api/admin/customers/{id}/status", customer.getId())
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(false));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + customer.getEmail()
                                + "\",\"password\":\"Password123\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCannotDisableOwnAccount() throws Exception {
        mockMvc.perform(put("/api/admin/customers/{id}/status", admin.getId())
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An administrator cannot disable their own account"));
    }

    @Test
    void orderAndPaymentFiltersRejectInvertedDateRanges() throws Exception {
        mockMvc.perform(get("/api/admin/orders")
                        .param("from", "2026-02-01")
                        .param("to", "2026-01-31")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("From date must not be after to date"));

        mockMvc.perform(get("/api/admin/payments")
                        .param("from", "2026-02-01")
                        .param("to", "2026-01-31")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user);
    }
}
