package com.pradeep.ecommerce.order;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pradeep.ecommerce.auth.JwtAuthenticationFilter;
import com.pradeep.ecommerce.exception.EmptyCartException;
import com.pradeep.ecommerce.exception.GlobalExceptionHandler;
import com.pradeep.ecommerce.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderService orderService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void checkoutRejectsEmptyCart() throws Exception {
        when(orderService.checkout(any(java.security.Principal.class)))
                .thenThrow(new EmptyCartException());

        mockMvc.perform(post("/api/orders/checkout")
                        .principal(() -> "pradeep@example.com"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void checkoutCreatesOrder() throws Exception {
        User user = mock(User.class);
        Order order = new Order(user);
        OrderResponse orderResponse = new OrderResponse(order);
        when(orderService.checkout(any(java.security.Principal.class)))
                .thenReturn(orderResponse);

        mockMvc.perform(post("/api/orders/checkout")
                        .principal(() -> "pradeep@example.com"))
                .andExpect(status().isCreated());
    }

    @Test
    void statusRejectsMissingStatus() throws Exception {
        mockMvc.perform(put("/api/orders/1/status")
                        .principal(() -> "pradeep@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
