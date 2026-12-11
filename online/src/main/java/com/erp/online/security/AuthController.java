package com.erp.online.security;

import java.util.List;
import java.util.Map;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {
    private final AuthorizationService authorization;
    public AuthController(AuthorizationService authorization) { this.authorization=authorization; }

    @GetMapping("/api/auth/csrf")
    public Map<String,String> csrf(CsrfToken token) {
        return Map.of("headerName",token.getHeaderName(),"token",token.getToken());
    }

    @GetMapping("/api/auth/me")
    public Map<String,Object> me() {
        var p=authorization.currentUser();
        return Map.of("userId",p.userId(),"userCode",p.userCode(),"displayName",p.displayName());
    }

    @GetMapping("/api/auth/permissions")
    public List<AuthorizationService.Grant> permissions() { return authorization.grants(); }

    @GetMapping("/api/admin/users")
    public List<Map<String,Object>> users() { return authorization.users(); }
}
