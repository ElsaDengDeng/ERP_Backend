package com.erp.online.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.time.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import com.erp.online.shared.controller.ApiExceptionHandler;

@SpringJUnitWebConfig(SecurityHttpTest.Config.class)
class SecurityHttpTest {
    @Configuration @EnableWebMvc
    @Import({SecurityConfiguration.class,AuthController.class,RoleAssignmentController.class,ApiExceptionHandler.class,BusinessProbe.class,
        com.erp.online.accounting.journal.controller.JournalOptionsController.class})
    static class Config {
        @Bean Clock clock() { return Clock.fixed(Instant.parse("2030-01-01T00:00:00Z"),ZoneOffset.UTC); }
        @Bean @Primary PasswordEncoder fastEncoder() { return new BCryptPasswordEncoder(4); }
        @Bean CredentialRepository credentials() { return mock(CredentialRepository.class); }
        @Bean JdbcTemplate jdbc() { return mock(JdbcTemplate.class); }
        @Bean LocalAuthenticationProvider provider(CredentialRepository r,PasswordEncoder p,Clock c) {
            return new LocalAuthenticationProvider(r,p,c);
        }
        @Bean TestAuthorization authorization(JdbcTemplate j,Clock c) { return new TestAuthorization(j,c); }
        @Bean RoleAssignmentService assignments(JdbcTemplate j,TestAuthorization a) { return new RoleAssignmentService(j,a); }
    }
    static class TestAuthorization extends AuthorizationService {
        boolean adminGrant=true;
        boolean businessGrant=false;
        TestAuthorization(JdbcTemplate j,Clock c) { super(j,c); }
        @Override public List<Grant> grants() {
            return currentUser().userId()==1 && adminGrant
                ? List.of(new Grant("app_user","manage","SYSTEM",null,null),new Grant("role_assignment","manage","SYSTEM",null,null))
                : List.of(new Grant("purchase_order","read","COMPANY",10L,null));
        }
        @Override public boolean legacyAllowed(String actor,String resource,String action) {
            return actor.equals("DEMO_ADMIN") && businessGrant;
        }
    }
    @org.springframework.web.bind.annotation.RestController
    static class BusinessProbe {
        @org.springframework.web.bind.annotation.GetMapping({"/api/projects","/api/production-dashboard","/api/sample-requests","/api/processing-instructions","/api/masters/sample-request-options"})
        public Map<String,Boolean> read() { return Map.of("allowed",true); }
    }
    @Autowired WebApplicationContext context;
    @Autowired CredentialRepository repository;
    @Autowired PasswordEncoder encoder;
    @Autowired JdbcTemplate jdbc;
    @Autowired TestAuthorization authorization;
    MockMvc mvc;

    @BeforeEach void setup() {
        reset(repository,jdbc); authorization.adminGrant=true; authorization.businessGrant=false;
        when(repository.findForLogin("DEMO_ADMIN")).thenReturn(Optional.of(credential(1,"DEMO_ADMIN")));
        when(repository.findForLogin("DEMO_USER")).thenReturn(Optional.of(credential(2,"DEMO_USER")));
        when(repository.sessionValid(any(),any())).thenReturn(true);
        when(jdbc.queryForList(anyString())).thenReturn(List.of(Map.of("UserCode","DEMO_ADMIN")));
        mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }
    CredentialRepository.Credential credential(long id,String code) {
        return new CredentialRepository.Credential(id,code,code,encoder.encode("sample-password"),true,0,null,"v1");
    }
    MockHttpSession login(String code) throws Exception {
        return (MockHttpSession)mvc.perform(post("/api/auth/login").with(csrf())
            .param("username",code).param("password","sample-password"))
            .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }
    @Test void anonymousRequestReturnsJson401() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }
    @Test void loginRequiresCsrfEvenBeforeAuthentication() throws Exception {
        mvc.perform(post("/api/auth/login").param("username","DEMO_ADMIN").param("password","sample-password"))
            .andExpect(status().isForbidden());
        verify(repository,never()).findForLogin(anyString());
    }
    @Test void actualCsrfEndpointAndLoginRotateSessionId() throws Exception {
        var result=mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty()).andReturn();
        var token=(CsrfToken)result.getRequest().getAttribute(CsrfToken.class.getName());
        var session=(MockHttpSession)result.getRequest().getSession(false);
        String previous=session.getId();
        mvc.perform(post("/api/auth/login").session(session).header(token.getHeaderName(),token.getToken())
            .param("username","DEMO_ADMIN").param("password","sample-password")).andExpect(status().isOk());
        assertNotEquals(previous,session.getId());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk())
            .andExpect(jsonPath("$.userCode").value("DEMO_ADMIN"))
            .andExpect(jsonPath("$.sessionVersion").doesNotExist()).andExpect(jsonPath("$.passwordHash").doesNotExist());
    }
    @Test void wrongPasswordReturns401AndNoAuthenticatedSession() throws Exception {
        var result=mvc.perform(post("/api/auth/login").with(csrf()).param("username","DEMO_ADMIN").param("password","wrong"))
            .andExpect(status().isUnauthorized()).andReturn();
        mvc.perform(get("/api/auth/me").session((MockHttpSession)result.getRequest().getSession()))
            .andExpect(status().isUnauthorized());
        verify(repository,times(1)).failed(any(),any());
    }
    @Test void onlyExplicitSystemGrantAllowsUserAdministration() throws Exception {
        mvc.perform(get("/api/admin/users").session(login("DEMO_ADMIN"))).andExpect(status().isOk());
        mvc.perform(get("/api/admin/users").session(login("DEMO_USER"))).andExpect(status().isForbidden());
    }
    @Test void privilegeRevocationAppliesToExistingSession() throws Exception {
        var session=login("DEMO_ADMIN"); authorization.adminGrant=false;
        mvc.perform(get("/api/admin/users").session(session)).andExpect(status().isForbidden());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());
    }
    @Test void disabledCredentialOrChangedPasswordInvalidatesExistingSession() throws Exception {
        var session=login("DEMO_ADMIN");
        when(repository.sessionValid(any(),any())).thenReturn(false);
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
        assertTrue(session.isInvalid());
    }
    @Test void logoutRequiresCsrfAndEndsSession() throws Exception {
        var session=login("DEMO_USER");
        mvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        assertTrue(session.isInvalid());
    }
    @Test void unmappedBusinessApiIsDeniedEvenToAdministrator() throws Exception {
        mvc.perform(get("/api/projects").session(login("DEMO_ADMIN"))).andExpect(status().isForbidden());
    }
    @Test void generalUserCannotReadOrMutateAssignmentApi() throws Exception {
        var session=login("DEMO_USER");
        mvc.perform(get("/api/admin/access/options").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/access/users/1/assignments").session(session).with(csrf())
            .contentType("application/json").content("{\"roleId\":1,\"scopeId\":1,\"validFrom\":\"2030-01-01T00:00:00Z\"}"))
            .andExpect(status().isForbidden());
    }
    @Test void assignmentMutationRequiresCsrfAndValidVersion() throws Exception {
        var session=login("DEMO_ADMIN");
        mvc.perform(post("/api/admin/access/users/2/assignments").session(session)
            .contentType("application/json").content("{}"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/access/users/2/assignments/1/revoke").session(session).with(csrf())
            .contentType("application/json").content("{\"version\":\"invalid\"}"))
            .andExpect(status().isBadRequest());
    }
    @Test void businessRoleOpensExistingApisWhileSystemAdminAloneAndGeneralUserRemainRestricted() throws Exception {
        var admin=login("DEMO_ADMIN"); var user=login("DEMO_USER");
        for(var path:List.of("/api/projects","/api/production-dashboard","/api/sample-requests","/api/processing-instructions","/api/masters/sample-request-options")) {
            mvc.perform(get(path).session(admin)).andExpect(status().isForbidden());
            authorization.businessGrant=true;
            mvc.perform(get(path).session(admin)).andExpect(status().isOk());
            mvc.perform(get(path).session(user)).andExpect(status().isForbidden());
            authorization.businessGrant=false;
        }
    }
    @Test void journalOptionsRequireExplicitBusinessAccess() throws Exception {
        mvc.perform(get("/api/accounting/journals/options").param("documentDate","2030-01-01"))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/accounting/journals/options").param("documentDate","2030-01-01").session(login("DEMO_USER")))
            .andExpect(status().isForbidden());
        authorization.businessGrant=true;
        mvc.perform(get("/api/accounting/journals/options").param("documentDate","2030-01-01").session(login("DEMO_ADMIN")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.accounts").isArray()).andExpect(jsonPath("$.fiscalPeriods").isArray());
    }
}
