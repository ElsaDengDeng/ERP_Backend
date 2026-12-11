package com.erp.online.security;

import java.io.IOException;
import java.time.Clock;
import java.time.OffsetDateTime;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Beanの自動Servlet登録を避け、SecurityFilterChain内でのみ生成する。 */
public class SessionValidationFilter extends OncePerRequestFilter {
    private final CredentialRepository credentials;
    private final Clock clock;
    public SessionValidationFilter(CredentialRepository credentials, Clock clock) {
        this.credentials=credentials; this.clock=clock;
    }
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)
            throws ServletException,IOException {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if (auth!=null && auth.getPrincipal() instanceof ErpPrincipal p
                && !credentials.sessionValid(p,OffsetDateTime.now(clock))) {
            SecurityContextHolder.clearContext();
            if(request.getSession(false)!=null) request.getSession(false).invalidate();
            SecurityConfiguration.jsonError(response,401,"再ログインが必要です。");
            return;
        }
        chain.doFilter(request,response);
    }
}
