package com.pradeep.ecommerce.payment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pradeep.ecommerce.auth.JwtAuthenticationFilter;
import com.pradeep.ecommerce.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PaymentService paymentService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void initiateValidatesRequiredFields() throws Exception {
        mockMvc.perform(post("/api/payments")
                        .principal(() -> "buyer@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":1,\"idempotencyKey\":\"\","
                                + "\"simulationMode\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.idempotencyKey").exists())
                .andExpect(jsonPath("$.fieldErrors.simulationMode").exists());
    }

    @Test
    void refundValidatesIdempotencyKey() throws Exception {
        mockMvc.perform(post("/api/payments/1/refund")
                        .principal(() -> "buyer@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idempotencyKey\":\"bad key\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.idempotencyKey").exists());
    }
}
