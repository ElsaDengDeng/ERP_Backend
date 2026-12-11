package com.erp.online.shared.logging;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestLoggingFilter extends OncePerRequestFilter {
    public static final String REQUEST_ID_HEADER = "X-Request-ID";
    private static final Pattern VALID_REQUEST_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");
    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        Map<String, String> previousContext = MDC.getCopyOfContextMap();
        String suppliedId = request.getHeader(REQUEST_ID_HEADER);
        String requestId = suppliedId != null && VALID_REQUEST_ID.matcher(suppliedId).matches()
                ? suppliedId : UUID.randomUUID().toString();
        long started = System.nanoTime();
        boolean failed = false;
        String method = safeText(request.getMethod());
        String path = safeText(request.getRequestURI());
        try {
            MDC.put("requestId", requestId);
            MDC.put("stage", "API");
            response.setHeader(REQUEST_ID_HEADER, requestId);
            log.info("event=api.start method={} path={}", method, path);
            filterChain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException | Error exception) {
            failed = true;
            log.error("event=api.error method={} path={} errorType={}",
                    method, path, exception.getClass().getSimpleName(), exception);
            throw exception;
        } finally {
            try {
                int status = failed ? Math.max(500, response.getStatus()) : response.getStatus();
                long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
                if (status >= 500) {
                    log.error("event=api.end method={} path={} status={} durationMs={}", method, path, status, durationMs);
                } else if (status >= 400) {
                    log.warn("event=api.end method={} path={} status={} durationMs={}", method, path, status, durationMs);
                } else {
                    log.info("event=api.end method={} path={} status={} durationMs={}", method, path, status, durationMs);
                }
            } finally {
                MDC.clear();
                if (previousContext != null) {
                    MDC.setContextMap(previousContext);
                }
            }
        }
    }

    private static String safeText(String value) {
        String sanitized = value.replaceAll("[\\r\\n\\t]", "_");
        return sanitized.substring(0, Math.min(sanitized.length(), 512));
    }
}
