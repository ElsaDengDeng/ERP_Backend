package com.erp.online.security;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class LocalAuthenticationProvider implements AuthenticationProvider {
    private final CredentialRepository credentials;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final String dummyHash;
    public LocalAuthenticationProvider(CredentialRepository credentials, PasswordEncoder encoder, Clock clock) {
        this.credentials=credentials; this.encoder=encoder; this.clock=clock;
        this.dummyHash=encoder.encode(java.util.UUID.randomUUID().toString());
    }

    @Override
    @Transactional(noRollbackFor=AuthenticationException.class)
    public Authentication authenticate(Authentication input) throws AuthenticationException {
        String name=input.getName();
        String password=input.getCredentials() instanceof String s ? s : "";
        var credential = name!=null && name.matches("[A-Z0-9_-]{1,50}")
                ? credentials.findForLogin(name).orElse(null) : null;
        boolean validLength=!password.isEmpty() && password.getBytes(StandardCharsets.UTF_8).length<=72;
        boolean matches=encoder.matches(validLength ? password : "", credential==null ? dummyHash : credential.passwordHash());
        OffsetDateTime now=OffsetDateTime.now(clock);
        boolean locked=credential!=null && credential.lockedUntil()!=null && now.isBefore(credential.lockedUntil());
        if (credential==null || !credential.active() || locked || !validLength || !matches) {
            if (credential!=null && credential.active() && !locked) credentials.failed(credential,now);
            throw new BadCredentialsException("ユーザーコードまたはパスワードを確認してください。");
        }
        credentials.succeeded(credential,now);
        var principal=new ErpPrincipal(credential.userId(),credential.userCode(),credential.displayName(),credential.sessionVersion());
        return UsernamePasswordAuthenticationToken.authenticated(principal,null,List.of());
    }

    @Override public boolean supports(Class<?> type) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(type);
    }
}
