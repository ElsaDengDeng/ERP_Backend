package com.erp.online.security;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class CredentialLockoutTest {
    final JdbcTemplate jdbc=mock(JdbcTemplate.class);
    final CredentialRepository repository=new CredentialRepository(jdbc);
    final OffsetDateTime now=OffsetDateTime.parse("2030-01-01T00:00:00Z");
    CredentialRepository.Credential credential(int failures,OffsetDateTime until) {
        return new CredentialRepository.Credential(1,"DEMO_USER","一般","hash",true,failures,until,"v1");
    }
    @Test void fifthFailureSetsFifteenMinuteLock() {
        repository.failed(credential(4,null),now);
        verify(jdbc).update(anyString(),eq(5),eq(now.plusMinutes(15)),eq(now),eq("DEMO_USER"),eq(1L));
    }
    @Test void expiredLockStartsFreshFailureCount() {
        repository.failed(credential(5,now.minusSeconds(1)),now);
        verify(jdbc).update(anyString(),eq(1),isNull(),eq(now),eq("DEMO_USER"),eq(1L));
    }
    @Test void successResetsBothFailureCountAndLock() {
        repository.succeeded(credential(4,null),now);
        verify(jdbc).update(contains("FailedLoginCount=0,LockedUntil=NULL"),eq(now),eq("DEMO_USER"),eq(1L));
    }
}
