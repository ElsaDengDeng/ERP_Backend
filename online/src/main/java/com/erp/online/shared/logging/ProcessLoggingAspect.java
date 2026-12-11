package com.erp.online.shared.logging;

import java.util.concurrent.TimeUnit;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.repository.Repository;
import org.springframework.stereotype.Component;

@Aspect
@Component
// Wrap transaction advice so service completion includes flush/commit failures.
@Order(Ordered.HIGHEST_PRECEDENCE + 100)
public class ProcessLoggingAspect {
    private static final Logger log = LoggerFactory.getLogger(ProcessLoggingAspect.class);

    @Around("execution(public * *(..)) && ("
            + "(@within(org.springframework.stereotype.Service) && within(com.erp.online..*)) || "
            + "(@within(org.springframework.stereotype.Repository) && within(com.erp.online..*)) || "
            + "target(org.springframework.data.repository.Repository) || "
            + "(execution(* com.erp.online.workflow.action..*.execute(..))))")
    public Object trace(ProceedingJoinPoint joinPoint) throws Throwable {
        String className = joinPoint.getTarget().getClass().getName();
        String stage = joinPoint.getTarget() instanceof Repository<?, ?> || className.contains(".repository.")
                ? "DB" : className.contains(".workflow.") ? "WORKFLOW" : "SERVICE";
        String previousStage = MDC.get("stage");
        String operation = joinPoint.getSignature().toShortString();
        long started = System.nanoTime();
        MDC.put("stage", stage);
        try {
            log.info("event=process.start operation={}", operation);
            Object result = joinPoint.proceed();
            log.info("event=process.end operation={} durationMs={}", operation, elapsedMs(started));
            return result;
        } catch (Throwable exception) {
            // Do not serialize method arguments, return values or validation payloads.
            if (exception instanceof IllegalArgumentException
                    || exception instanceof jakarta.validation.ConstraintViolationException) {
                log.warn("event=process.error operation={} durationMs={} errorType={}",
                        operation, elapsedMs(started), exception.getClass().getSimpleName());
            } else {
                log.error("event=process.error operation={} durationMs={} errorType={}",
                        operation, elapsedMs(started), exception.getClass().getSimpleName());
            }
            throw exception;
        } finally {
            if (previousStage == null) {
                MDC.remove("stage");
            } else {
                MDC.put("stage", previousStage);
            }
        }
    }

    private static long elapsedMs(long started) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
    }
}
