package com.erp.online.shared.logging;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.ServletException;

class RequestLoggingFilterTest {
    private final RequestLoggingFilter filter = new RequestLoggingFilter();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void forwardsRequestIdAndRestoresCallingContext() throws Exception {
        MDC.setContextMap(Map.of("stage", "OUTER", "requestId", "outer-id", "other", "preserved"));
        Map<String, String> original = MDC.getCopyOfContextMap();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/purchase-orders");
        request.addHeader("X-Request-ID", "erp-test-001");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
            assertEquals("erp-test-001", MDC.get("requestId"));
            assertEquals("API", MDC.get("stage"));
        });

        assertEquals("erp-test-001", response.getHeader("X-Request-ID"));
        assertEquals(original, MDC.getCopyOfContextMap());
    }

    @Test
    void generatesDifferentIdsAndLeavesNoContextForNextRequest() throws Exception {
        MockHttpServletResponse first = new MockHttpServletResponse();
        MockHttpServletResponse second = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET", "/api/first"), first, (req, res) -> {});
        assertNull(MDC.get("requestId"));
        filter.doFilter(new MockHttpServletRequest("GET", "/api/second"), second, (req, res) -> {});
        assertNotEquals(first.getHeader("X-Request-ID"), second.getHeader("X-Request-ID"));
        assertDoesNotThrow(() -> UUID.fromString(first.getHeader("X-Request-ID")));
        assertNull(MDC.get("stage"));
    }

    @Test
    void replacesUnsafeOrOversizedClientIds() throws Exception {
        for (String invalidId : new String[] {"bad\r\nInjected: value", "a".repeat(65), ""}) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");
            request.addHeader("X-Request-ID", invalidId);
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, (req, res) -> {});
            assertDoesNotThrow(() -> UUID.fromString(response.getHeader("X-Request-ID")));
        }
    }

    @Test
    void preservesHandledErrorStatus() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET", "/api/test"), response,
                (req, res) -> response.setStatus(400));
        assertEquals(400, response.getStatus());
        assertNotNull(response.getHeader("X-Request-ID"));
        assertNull(MDC.get("requestId"));
    }

    @Test
    void rethrowsFailureAndRestoresContext() {
        MDC.put("stage", "OUTER");
        ServletException failure = new ServletException("test failure");
        MockHttpServletResponse response = new MockHttpServletResponse();
        ServletException actual = assertThrows(ServletException.class,
                () -> filter.doFilter(new MockHttpServletRequest("GET", "/api/test"), response,
                        (req, res) -> { throw failure; }));
        assertSame(failure, actual);
        assertEquals("OUTER", MDC.get("stage"));
        assertNull(MDC.get("requestId"));
        assertNotNull(response.getHeader("X-Request-ID"));
    }
}
