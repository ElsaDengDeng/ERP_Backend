package com.erp.online.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class LocalAuthenticationProviderTest {
    private final CredentialRepository repository=mock(CredentialRepository.class);
    private final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder(4);
    private final Clock clock=Clock.fixed(Instant.parse("2030-01-01T00:00:00Z"),ZoneOffset.UTC);
    private LocalAuthenticationProvider provider;
    private CredentialRepository.Credential credential;
    @BeforeEach void setup() {
        credential=new CredentialRepository.Credential(1,"DEMO_ADMIN","管理者",encoder.encode("correct-password"),true,0,null,"v1");
        when(repository.findForLogin("DEMO_ADMIN")).thenReturn(Optional.of(credential));
        provider=new LocalAuthenticationProvider(repository,encoder,clock);
    }
    private UsernamePasswordAuthenticationToken attempt(String name,String password) {
        return UsernamePasswordAuthenticationToken.unauthenticated(name,password);
    }
    @Test void successfulLoginDoesNotRetainPasswordOrGrantImplicitAdminAuthority() {
        var auth=provider.authenticate(attempt("DEMO_ADMIN","correct-password"));
        assertEquals(1,((ErpPrincipal)auth.getPrincipal()).userId());
        assertNull(auth.getCredentials()); assertTrue(auth.getAuthorities().isEmpty());
        verify(repository).succeeded(credential,OffsetDateTime.now(clock));
    }
    @Test void badPasswordRecordsFailure() {
        assertThrows(BadCredentialsException.class,()->provider.authenticate(attempt("DEMO_ADMIN","wrong")));
        verify(repository).failed(credential,OffsetDateTime.now(clock));
        verify(repository,never()).succeeded(any(),any());
    }
    @Test void unknownAndInvalidNamesAreRejected() {
        when(repository.findForLogin("UNKNOWN")).thenReturn(Optional.empty());
        assertThrows(BadCredentialsException.class,()->provider.authenticate(attempt("UNKNOWN","correct-password")));
        assertThrows(BadCredentialsException.class,()->provider.authenticate(attempt("DEMO_ADMIN ","correct-password")));
        verify(repository,never()).findForLogin("DEMO_ADMIN ");
    }
    @Test void disabledUserCannotLoginWithCorrectPassword() {
        when(repository.findForLogin("DEMO_ADMIN")).thenReturn(Optional.of(new CredentialRepository.Credential(
            1,"DEMO_ADMIN","管理者",credential.passwordHash(),false,0,null,"v1")));
        assertThrows(BadCredentialsException.class,()->provider.authenticate(attempt("DEMO_ADMIN","correct-password")));
        verify(repository,never()).succeeded(any(),any());
    }
    @Test void lockedAccountRemainsLockedAndDoesNotExtendLockOnEachRequest() {
        when(repository.findForLogin("DEMO_ADMIN")).thenReturn(Optional.of(new CredentialRepository.Credential(
            1,"DEMO_ADMIN","管理者",credential.passwordHash(),true,5,OffsetDateTime.now(clock).plusMinutes(1),"v1")));
        assertThrows(BadCredentialsException.class,()->provider.authenticate(attempt("DEMO_ADMIN","correct-password")));
        verify(repository,never()).failed(any(),any());
    }
    @Test void passwordOverBcryptByteLimitCannotAuthenticate() {
        assertThrows(BadCredentialsException.class,()->provider.authenticate(attempt("DEMO_ADMIN","あ".repeat(25))));
        verify(repository).failed(credential,OffsetDateTime.now(clock));
    }
}
