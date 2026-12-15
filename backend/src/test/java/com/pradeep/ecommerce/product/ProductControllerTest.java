package com.pradeep.ecommerce.product;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Collections;

import com.pradeep.ecommerce.exception.GlobalExceptionHandler;
import com.pradeep.ecommerce.exception.ProductNotFoundException;
import com.pradeep.ecommerce.auth.JwtAuthenticationFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void createReturnsCreatedProduct() throws Exception {
        ProductResponse response = new ProductResponse(
                1L, "Laptop", "Office laptop", new BigDecimal("999.99"), 10,
                null, null);
        when(productService.create(any(ProductRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Laptop\",\"description\":\"Office laptop\","
                                + "\"price\":999.99,\"stockQuantity\":10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L))
                .andExpect(jsonPath("$.data.name").value("Laptop"));
    }

    @Test
    void createRejectsInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"price\":-1,\"stockQuantity\":-2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists())
                .andExpect(jsonPath("$.fieldErrors.stockQuantity").exists());
    }

    @Test
    void createRejectsPricesWithMoreThanTwoFractionalDigits() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Laptop\",\"price\":1.001,\"stockQuantity\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price").exists());
    }

    @Test
    void createAndUpdateRejectTooShortNameAndZeroPrice() throws Exception {
        String request = "{\"name\":\" x \",\"price\":0,\"stockQuantity\":0}";
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists());
        mockMvc.perform(put("/api/products/1").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists());
    }

    @Test
    void createAcceptsMaximumLengthsAndSmallestPositivePrice() throws Exception {
        String name = "N".repeat(150);
        String description = "D".repeat(1000);
        when(productService.create(any(ProductRequest.class))).thenReturn(
                new ProductResponse(1L, name, description, new BigDecimal("0.01"), 0, null, null));

        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"description\":\"" + description
                                + "\",\"price\":0.01,\"stockQuantity\":0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value(name));
    }

    @Test
    void createRejectsFieldsBeyondMaximumLengths() throws Exception {
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + "N".repeat(151) + "\",\"description\":\""
                                + "D".repeat(1001) + "\",\"price\":1,\"stockQuantity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.description").exists());
    }

    @Test
    void getReturnsNotFoundForMissingProduct() throws Exception {
        when(productService.findById(99L)).thenThrow(new ProductNotFoundException(99L));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Product not found with id: 99"));
    }

    @Test
    void searchReturnsPagedProductsAndPassesSearchOptions() throws Exception {
        ProductResponse product = new ProductResponse(
                1L, "Laptop Pro", "Office laptop", new BigDecimal("999.99"), 10, null, null);
        when(productService.search("Laptop", new BigDecimal("500"), new BigDecimal("1500"),
                1, 5, "price", "desc"))
                .thenReturn(new ProductSearchResponse(
                        Collections.singletonList(product), 1, 5, 6, 2, false, true));

        mockMvc.perform(get("/api/products/search")
                        .param("name", "Laptop")
                        .param("minPrice", "500")
                        .param("maxPrice", "1500")
                        .param("page", "1")
                        .param("size", "5")
                        .param("sortBy", "price")
                        .param("sortDirection", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].name").value("Laptop Pro"))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(5))
                .andExpect(jsonPath("$.data.totalElements").value(6))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.first").value(false))
                .andExpect(jsonPath("$.data.last").value(true));

        verify(productService).search("Laptop", new BigDecimal("500"), new BigDecimal("1500"),
                1, 5, "price", "desc");
    }

    @Test
    void searchReturnsBadRequestForInvalidBounds() throws Exception {
        when(productService.search(null, new BigDecimal("20"), new BigDecimal("10"),
                0, 10, "name", "asc"))
                .thenThrow(new InvalidProductSearchException(
                        "Minimum price must not exceed maximum price"));

        mockMvc.perform(get("/api/products/search")
                        .param("minPrice", "20")
                        .param("maxPrice", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Minimum price must not exceed maximum price"));
    }

    @Test
    void searchRejectsNonNumericPageParameter() throws Exception {
        mockMvc.perform(get("/api/products/search").param("page", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.page").value("Invalid value"));
    }

    @Test
    void updateReturnsUpdatedProduct() throws Exception {
        ProductResponse response = new ProductResponse(
                1L, "Laptop Pro", "Updated", new BigDecimal("1099.99"), 8,
                null, null);
        when(productService.update(eq(1L), any(ProductRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Laptop Pro\",\"description\":\"Updated\","
                                + "\"price\":1099.99,\"stockQuantity\":8}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Laptop Pro"));
    }
}
