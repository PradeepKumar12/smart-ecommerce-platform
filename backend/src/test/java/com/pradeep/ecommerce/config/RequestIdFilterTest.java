package com.pradeep.ecommerce.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();

    @AfterEach
    void clearRequestId() {
        MDC.remove(RequestIdFilter.MDC_KEY);
    }

    @Test
    void generatesResponseIdAndIgnoresClientSuppliedId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(RequestIdFilter.HEADER_NAME, "client-controlled");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> idObservedInChain = new AtomicReference<>();
        FilterChain chain = (servletRequest, servletResponse) ->
                idObservedInChain.set(MDC.get(RequestIdFilter.MDC_KEY));

        filter.doFilter(request, response, chain);

        String responseId = response.getHeader(RequestIdFilter.HEADER_NAME);
        assertNotNull(responseId);
        assertNotEquals("client-controlled", responseId);
        assertEquals(responseId, idObservedInChain.get());
        assertDoesNotThrow(() -> UUID.fromString(responseId));
        assertNull(MDC.get(RequestIdFilter.MDC_KEY));
    }

    @Test
    void restoresPreviousMdcValueWhenChainFails() {
        String previousId = "outer-request";
        MDC.put(RequestIdFilter.MDC_KEY, previousId);
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (servletRequest, servletResponse) -> {
            throw new ServletException("expected");
        };

        assertThrows(ServletException.class, () -> filter.doFilter(request, response, chain));

        assertEquals(previousId, MDC.get(RequestIdFilter.MDC_KEY));
    }
}
