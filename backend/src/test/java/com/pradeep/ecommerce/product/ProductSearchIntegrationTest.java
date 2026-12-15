package com.pradeep.ecommerce.product;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProductSearchIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ProductRepository products;

    private String prefix;

    @BeforeEach
    void setUp() {
        prefix = UUID.randomUUID().toString();
        products.save(new Product(prefix + " Alpha", null, new BigDecimal("10.00"), 1));
        products.save(new Product(prefix + " Beta", null, new BigDecimal("20.00"), 1));
        products.save(new Product(prefix + " Gamma", null, new BigDecimal("30.00"), 1));
        products.flush();
    }

    @Test
    void rootSearchCombinesFiltersSortAndPagination() throws Exception {
        mockMvc.perform(get("/api/products").param("name", prefix.toUpperCase())
                        .param("minPrice", "10.00").param("maxPrice", "20.00")
                        .param("page", "1").param("size", "1").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].name").value(prefix + " Alpha"))
                .andExpect(jsonPath("$.data.content[1]").doesNotExist())
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.totalPages").value(2));
    }

    @Test
    void legacyListRemainsAnArrayAndBothSearchRoutesUseDefaults() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isArray());
        mockMvc.perform(get("/api/products").param("unrelated", "value"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isArray());
        mockMvc.perform(get("/api/products").param("page", "0"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.size").value(10))
                .andExpect(jsonPath("$.data.page").value(0));
        mockMvc.perform(get("/api/products/search"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.size").value(10))
                .andExpect(jsonPath("$.data.page").value(0));
    }

    @Test
    void searchSupportsLegacySortAndReturnsEmptyPages() throws Exception {
        mockMvc.perform(get("/api/products/search").param("name", prefix)
                        .param("sortBy", "price").param("sortDirection", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].name").value(prefix + " Gamma"))
                .andExpect(jsonPath("$.data.totalElements").value(3));
        mockMvc.perform(get("/api/products").param("name", "absent-" + prefix).param("size", "100"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.size").value(100))
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.data.totalPages").value(0));
    }

    @Test
    void priceSortUsesIdAsStableTiebreakerAcrossPages() throws Exception {
        products.saveAndFlush(new Product(prefix + " Delta", null, new BigDecimal("10.00"), 1));
        mockMvc.perform(get("/api/products").param("name", prefix)
                        .param("minPrice", "10").param("maxPrice", "10")
                        .param("size", "1").param("page", "0").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].name").value(prefix + " Alpha"));
        mockMvc.perform(get("/api/products").param("name", prefix)
                        .param("minPrice", "10").param("maxPrice", "10")
                        .param("size", "1").param("page", "1").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].name").value(prefix + " Delta"));
    }

    @Test
    void rejectsInvalidSearchParameters() throws Exception {
        mockMvc.perform(get("/api/products").param("minPrice", "20").param("maxPrice", "10"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products").param("size", "101"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products").param("page", "-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products").param("sort", "stockQuantity,asc"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("sort", "price,sideways"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("sort", "price"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("sort", ""))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("sort", "price,"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("sort", "price,asc", "name,desc"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/products/search").param("sort", "price,asc").param("sortBy", "name"))
                .andExpect(status().isBadRequest());
    }
}
