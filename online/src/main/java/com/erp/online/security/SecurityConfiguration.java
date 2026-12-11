package com.erp.online.security;

import java.io.IOException;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import jakarta.servlet.http.HttpServletResponse;

@Configuration
@org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
public class SecurityConfiguration {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }

    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http,LocalAuthenticationProvider provider,
            CredentialRepository credentials,Clock clock,AuthorizationService authorization) throws Exception {
        // 親AuthenticationManagerへの再試行による、失敗回数の二重計上を避ける。
        http.authenticationManager(new org.springframework.security.authentication.ProviderManager(java.util.List.of(provider)))
            .authorizeHttpRequests(r -> r
                .requestMatchers("/api/auth/csrf","/api/auth/login").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.GET,"/api/projects","/api/projects/**")
                    .access(legacy(authorization,"project","read"))
                .requestMatchers(org.springframework.http.HttpMethod.GET,"/api/production-dashboard")
                    .access(legacy(authorization,"production_dashboard","read"))
                .requestMatchers(org.springframework.http.HttpMethod.GET,"/api/sample-requests","/api/sample-requests/**")
                    .access(legacy(authorization,"sample_request","read"))
                .requestMatchers(org.springframework.http.HttpMethod.POST,"/api/sample-requests")
                    .access(legacy(authorization,"sample_request","create"))
                .requestMatchers(org.springframework.http.HttpMethod.GET,"/api/processing-instructions","/api/processing-instructions/**")
                    .access(legacy(authorization,"processing_instruction","read"))
                .requestMatchers(org.springframework.http.HttpMethod.POST,"/api/processing-instructions")
                    .access(legacy(authorization,"processing_instruction","create"))
                .requestMatchers(org.springframework.http.HttpMethod.GET,"/api/masters/sample-request-options")
                    .access(legacy(authorization,"master","read"))
                .requestMatchers("/api/auth/me","/api/auth/permissions","/api/admin/users","/api/admin/access/**",
                                 "/api/metadata/layouts/**","/api/accounting/journals","/api/accounting/journals/**",
                                 "/api/purchase-orders","/api/purchase-orders/**","/api/workflows/**").authenticated()
                // 会社への帰属・権限対応が未実装のAPIはログイン後も拒否する。
                .anyRequest().denyAll())
            .formLogin(f -> f.loginProcessingUrl("/api/auth/login")
                .successHandler((request,response,auth) -> {
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"authenticated\":true}");
                })
                .failureHandler((request,response,error) -> jsonError(response,401,"ユーザーコードまたはパスワードを確認してください。")))
            .logout(l -> l.logoutUrl("/api/auth/logout")
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler((request,response,auth) -> response.setStatus(204)))
            .requestCache(c -> c.disable())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((request,response,error) -> jsonError(response,401,"認証が必要です。"))
                .accessDeniedHandler((request,response,error) -> jsonError(response,403,"この操作の権限がありません。")))
            .addFilterBefore(new SessionValidationFilter(credentials,clock),AuthorizationFilter.class);
        // Spring Security標準のSession認証/Session ID再生成/CSRF保護を使用する。
        return http.build();
    }

    private org.springframework.security.authorization.AuthorizationManager<org.springframework.security.web.access.intercept.RequestAuthorizationContext>
            legacy(AuthorizationService authorization,String resource,String action) {
        return (authentication,context) -> new org.springframework.security.authorization.AuthorizationDecision(
            authentication.get().getPrincipal() instanceof ErpPrincipal p && authorization.legacyAllowed(p.userCode(),resource,action));
    }

    static void jsonError(HttpServletResponse response,int status,String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"status\":"+status+",\"message\":\""+message+"\"}");
    }
}
