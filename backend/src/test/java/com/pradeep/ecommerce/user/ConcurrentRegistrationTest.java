package com.pradeep.ecommerce.user;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ConcurrentRegistrationTest {

    @Autowired
    private MockMvc mockMvc;

    @SpyBean
    private PasswordEncoder passwordEncoder;

    @Test
    void concurrentDuplicateEmailReturnsConflict() throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        doAnswer(invocation -> {
            barrier.await(10, TimeUnit.SECONDS);
            return invocation.callRealMethod();
        }).when(passwordEncoder).encode(any(CharSequence.class));

        String email = "concurrent-" + UUID.randomUUID() + "@example.com";
        String json = "{\"firstName\":\"Test\",\"lastName\":\"User\",\"email\":\""
                + email + "\",\"password\":\"Password123!\"}";
        String upperCaseJson = json.replace(email, email.toUpperCase(Locale.ROOT));
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = executor.submit(() -> register(json));
            Future<Integer> second = executor.submit(() -> register(upperCaseJson));
            List<Integer> statuses = Arrays.asList(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS));
            assertTrue(statuses.contains(201));
            assertTrue(statuses.contains(409));
        } finally {
            executor.shutdownNow();
        }
    }

    private int register(String json) throws Exception {
        return mockMvc.perform(post("/api/auth/register")
                        .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                        .content(Objects.requireNonNull(json)))
                .andReturn().getResponse().getStatus();
    }
}
