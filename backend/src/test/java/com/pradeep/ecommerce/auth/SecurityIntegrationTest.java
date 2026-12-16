package com.pradeep.ecommerce.auth;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

import com.pradeep.ecommerce.user.User;
import com.pradeep.ecommerce.user.UserRepository;
import com.pradeep.ecommerce.user.UserRole;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest(properties = "springdoc.api-docs.enabled=true")
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Value("${app.jwt.secret}")
    private String secret;

    private User customer;
    private User admin;
    private User seller;

    @BeforeEach
    void createUsers() {
        String suffix = UUID.randomUUID().toString();
        String password = passwordEncoder.encode("Password123");
        customer = userRepository.save(new User("Test", "Customer", "customer-" + suffix + "@example.com",
                password, UserRole.CUSTOMER));
        admin = userRepository.save(new User("Test", "Admin", "admin-" + suffix + "@example.com",
                password, UserRole.ADMIN));
        seller = userRepository.save(new User("Test", "Seller", "seller-" + suffix + "@example.com",
                password, UserRole.SELLER));
    }

    @Test
    void currentUserRequiresValidAuthenticationAndReturnsUser() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
        mockMvc.perform(get("/api/auth/me").header("Authorization", bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(customer.getId()))
                .andExpect(jsonPath("$.data.email").value(customer.getEmail()))
                .andExpect(jsonPath("$.data.password").doesNotExist());
    }

    @Test
    void requestIdIsGeneratedForResponsesAndExposedToCorsClients() throws Exception {
        String requestId = mockMvc.perform(get("/api/health")
                        .header("Origin", "http://localhost:5173")
                        .header("X-Request-ID", "client-controlled"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Expose-Headers", "X-Request-ID"))
                .andReturn()
                .getResponse()
                .getHeader("X-Request-ID");

        assertNotNull(requestId);
        assertNotEquals("client-controlled", requestId);
        assertDoesNotThrow(() -> UUID.fromString(requestId));
    }

    @Test
    void userReadAllowsOwnerAndAdminButNotAnotherCustomer() throws Exception {
        mockMvc.perform(get("/api/users/{id}", customer.getId()).header("Authorization", bearer(customer)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/users/{id}", customer.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(customer.getId()));
        mockMvc.perform(get("/api/users/{id}", customer.getId()).header("Authorization", bearer(seller)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/users/{id}", Long.MAX_VALUE).header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound());
    }

    @Test
    void sellerCannotCreateProducts() throws Exception {
        mockMvc.perform(post("/api/products").header("Authorization", bearer(seller))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Laptop\",\"price\":999.99,\"stockQuantity\":10}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void expiredTamperedAndStaleRoleTokensAreRejected() throws Exception {
        long now = System.currentTimeMillis();
        String expired = Jwts.builder().setSubject(customer.getEmail()).claim("role", "CUSTOMER")
                .setExpiration(new Date(now - 60_000))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
        String otherKeyToken = Jwts.builder().setSubject(customer.getEmail()).claim("role", "CUSTOMER")
                .setExpiration(new Date(now + 60_000))
                .signWith(Keys.hmacShaKeyFor("different-test-key-at-least-32-bytes-long".getBytes(StandardCharsets.UTF_8)),
                        SignatureAlgorithm.HS256)
                .compact();
        String valid = jwtService.generateToken(customer);
        String tampered = valid.substring(0, valid.lastIndexOf('.') + 1)
                + otherKeyToken.substring(otherKeyToken.lastIndexOf('.') + 1);
        String staleRole = Jwts.builder().setSubject(customer.getEmail()).claim("role", "ADMIN")
                .setExpiration(new Date(now + 60_000))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();

        for (String token : new String[] {expired, tampered, staleRole}) {
            mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("Unauthorized"));
        }
    }

    @Test
    void registrationCannotSelectRoleAndRegisteredUserCanLogin() throws Exception {
        String email = "registered-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Test\",\"lastName\":\"User\",\"email\":\"" + email
                                + "\",\"password\":\"Password123!\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.data.password").doesNotExist());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Password123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.role").value("CUSTOMER"));
        User registered = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        org.junit.jupiter.api.Assertions.assertNotEquals("Password123!", registered.getPassword());
        org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches("Password123!", registered.getPassword()));

        mockMvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Test\",\"lastName\":\"User\",\"email\":\""
                                + email.toUpperCase(java.util.Locale.ROOT) + "\",\"password\":\"Password123!\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void authRegistrationRejectsWeakPasswordButLegacyLoginStillWorks() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Test\",\"lastName\":\"User\","
                                + "\"email\":\"new@example.com\",\"password\":\"Password123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + customer.getEmail() + "\",\"password\":\"Password123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void invalidCredentialsHaveSameResponseForUnknownEmailAndWrongPassword() throws Exception {
        String wrongPassword = "{\"email\":\"" + customer.getEmail() + "\",\"password\":\"WrongPassword\"}";
        String unknownUser = "{\"email\":\"missing-" + UUID.randomUUID()
                + "@example.com\",\"password\":\"WrongPassword\"}";
        String first = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(wrongPassword))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        String second = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(unknownUser))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        org.junit.jupiter.api.Assertions.assertEquals(mapper.readTree(first).get("message"),
                mapper.readTree(second).get("message"));
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user);
    }

    private RequestPostProcessor remoteAddress(String address) {
        return (MockHttpServletRequest request) -> {
            request.setRemoteAddr(address);
            return request;
        };
    }

    @Test
    void productCreationRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Laptop\",\"price\":999.99,\"stockQuantity\":10}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Authentication is required"));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotCreateProducts() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Laptop\",\"price\":999.99,\"stockQuantity\":10}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotListUsers() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access is denied"));
    }

    @Test
    void customerCannotAccessSellerOrAdminRoutes() throws Exception {
        mockMvc.perform(get("/api/seller/profile").header("Authorization", bearer(customer)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/customers").header("Authorization", bearer(customer)))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginRateLimitReturnsTooManyRequestsAfterTenAttempts() throws Exception {
        String clientAddress = "198.51.100.77";
        String requestBody = "{\"email\":\"missing@example.com\",\"password\":\"WrongPassword\"}";
        for (int attempt = 0; attempt < 10; attempt++) {
            mockMvc.perform(post("/api/auth/login")
                            .with(remoteAddress(clientAddress))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                        .with(remoteAddress(clientAddress))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "60"))
                .andExpect(jsonPath("$.error").value("Too Many Requests"));
    }

    @Test
    void corsAllowsOnlyConfiguredOriginsWithoutCredentials() throws Exception {
        mockMvc.perform(options("/api/auth/me")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));

        mockMvc.perform(options("/api/auth/me")
                        .header("Origin", "https://untrusted.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void securityHeadersArePresentOnApiResponses() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string(
                        "Permissions-Policy", "camera=(), microphone=(), geolocation=()"));
    }

    @Test
    void passwordEncoderUsesConfiguredBcryptStrength() {
        org.junit.jupiter.api.Assertions.assertTrue(
                passwordEncoder.encode("Password123!").startsWith("$2a$12$"));
    }

    @Test
    void openApiDocumentIncludesProductSearch() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Smart E-Commerce Platform API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.paths['/api/products/search']").exists());
    }

    @Test
    void loginValidationRejectsInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"invalid\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginValidationRejectsOverlongPassword() throws Exception {
        String password = "a".repeat(73);
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@example.com\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void registrationRejectsPasswordsThatExceedBcryptByteLimit() throws Exception {
        String password = "Aa1!" + "é".repeat(35);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Test\",\"lastName\":\"User\","
                                + "\"email\":\"unicode-" + UUID.randomUUID()
                                + "@example.com\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.passwordBcryptLengthValid").exists());
    }
}
