package com.pradeep.ecommerce.seller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class SellerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void sellerRegistrationProfileProductAndOwnershipRoutesWork() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String emailA = "seller-a-" + suffix + "@example.com";
        String emailB = "seller-b-" + suffix + "@example.com";
        String tokenA = registerAndLogin(emailA, "Store A");
        String tokenB = registerAndLogin(emailB, "Store B");

        mockMvc.perform(get("/api/seller/profile").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.storeName").value("Store A"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        mockMvc.perform(put("/api/seller/profile").header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"storeName\":\"Updated Store\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.storeName").value("Updated Store"));

        MvcResult created = mockMvc.perform(post("/api/seller/products")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Seller Laptop-" + suffix
                                + "\",\"description\":\"Seller owned\",\"price\":999.99,\"stockQuantity\":10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.stockQuantity").value(10))
                .andReturn();
        JsonNode createdJson = objectMapper.readTree(created.getResponse().getContentAsString());
        long productId = createdJson.get("data").get("id").asLong();

        mockMvc.perform(put("/api/seller/products/{id}", productId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Stolen-" + suffix
                                + "\",\"description\":\"Not allowed\",\"price\":1.00,\"stockQuantity\":1}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/seller/products").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(put("/api/seller/inventory/{id}", productId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stockQuantity\":99}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/seller/orders/{id}", Long.MAX_VALUE)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());
    }

    private String registerAndLogin(String email, String storeName) throws Exception {
        mockMvc.perform(post("/api/seller/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Test\",\"lastName\":\"Seller\",\"email\":\"" + email
                                + "\",\"password\":\"Password123!\",\"storeName\":\"" + storeName + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.storeName").value(storeName))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Password123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("SELLER"))
                .andReturn();
        JsonNode json = objectMapper.readTree(login.getResponse().getContentAsString());
        return json.get("data").get("token").asText();
    }
}
