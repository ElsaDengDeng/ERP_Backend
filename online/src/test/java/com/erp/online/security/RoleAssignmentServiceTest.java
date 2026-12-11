package com.erp.online.security;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import com.erp.online.shared.exception.ApiBusinessException;

@SpringJUnitConfig(RoleAssignmentServiceTest.Config.class)
class RoleAssignmentServiceTest {
    static final OffsetDateTime NOW=OffsetDateTime.parse("2030-01-01T00:00:00Z");
    @Configuration @EnableTransactionManagement
    static class Config {
        @Bean DataSource source() { return new DriverManagerDataSource("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MSSQLServer;DATABASE_TO_UPPER=false;DB_CLOSE_DELAY=-1","sa",""); }
        @Bean JdbcTemplate jdbc(DataSource source) { return new JdbcTemplate(source); }
        @Bean PlatformTransactionManager transactionManager(DataSource source) { return new DataSourceTransactionManager(source); }
        @Bean AuthorizationService authorization(JdbcTemplate jdbc) { return new AuthorizationService(jdbc,Clock.fixed(NOW.toInstant(),ZoneOffset.UTC)); }
        @Bean RoleAssignmentService assignments(JdbcTemplate jdbc,AuthorizationService authorization) { return new RoleAssignmentService(jdbc,authorization); }
    }
    @Autowired JdbcTemplate jdbc;
    @Autowired RoleAssignmentService service;
    @Autowired AuthorizationService authorization;
    @BeforeEach void setup() throws Exception {
        jdbc.execute("DROP ALL OBJECTS"); jdbc.execute("CREATE SCHEMA dbo");
        for (String sql:List.of(
            "CREATE TABLE dbo.M_AppUser(AppUser_ID BIGINT PRIMARY KEY,UserCode VARCHAR(50),DisplayName VARCHAR(100),Active BIT)",
            "CREATE TABLE dbo.M_Company(Company_ID BIGINT PRIMARY KEY,Name VARCHAR(100),Active BIT)",
            "CREATE TABLE dbo.M_Department(Company_ID BIGINT,Department_ID BIGINT,Name VARCHAR(100),Active BIT)",
            "CREATE TABLE dbo.M_Role(Role_ID BIGINT PRIMARY KEY,Code VARCHAR(80),Name VARCHAR(100),Active BIT)",
            "CREATE TABLE dbo.M_Permission(Permission_ID BIGINT PRIMARY KEY,ResourceCode VARCHAR(80),ActionCode VARCHAR(30),ScopeKind VARCHAR(6),Active BIT)",
            "CREATE TABLE dbo.R_RolePermission(Role_ID BIGINT,Permission_ID BIGINT,Active BIT)",
            "CREATE TABLE dbo.M_DataScope(DataScope_ID BIGINT PRIMARY KEY,Code VARCHAR(80),Name VARCHAR(100),ScopeType VARCHAR(20),Company_ID BIGINT,Department_ID BIGINT,Active BIT)",
            "CREATE TABLE dbo.R_UserRoleAssignment(UserRoleAssignment_ID BIGINT IDENTITY PRIMARY KEY,AppUser_ID BIGINT,Role_ID BIGINT,DataScope_ID BIGINT,ValidFrom TIMESTAMP WITH TIME ZONE,ValidTo TIMESTAMP WITH TIME ZONE,Active BIT DEFAULT 1,CreatedAt TIMESTAMP WITH TIME ZONE,CreatedBy VARCHAR(100),UpdatedAt TIMESTAMP WITH TIME ZONE,UpdatedBy VARCHAR(100),VersionNo BINARY(8) DEFAULT X'0000000000000001')",
            "CREATE TABLE dbo.T_AuthorizationAssignmentAudit(AssignmentAudit_ID BIGINT IDENTITY PRIMARY KEY,Operation VARCHAR(6),ActorUser_ID BIGINT,ActorCode VARCHAR(50),TargetUser_ID BIGINT,TargetCode VARCHAR(50),UserRoleAssignment_ID BIGINT,Role_ID BIGINT,RoleCode VARCHAR(80),DataScope_ID BIGINT,ScopeCode VARCHAR(80),ValidFrom TIMESTAMP WITH TIME ZONE,ValidTo TIMESTAMP WITH TIME ZONE,AssignmentActive BIT,OccurredAt TIMESTAMP WITH TIME ZONE)"
        )) jdbc.execute(sql);
        try(var resource=getClass().getResourceAsStream("/Authorization_Create.sql")) {
            assertNotNull(resource);
            var matcher=Pattern.compile("EXEC sys\\.sp_executesql N'([\\s\\S]*?)';").matcher(new String(resource.readAllBytes(),StandardCharsets.UTF_8));
            assertTrue(matcher.find()); jdbc.execute(matcher.group(1).replace("''","'"));
        }
        jdbc.update("INSERT INTO dbo.M_AppUser VALUES (1,'ADMIN','管理者',1),(2,'USER','一般ユーザー',1),(3,'STOPPED','停止中',0)");
        jdbc.update("INSERT INTO dbo.M_Company VALUES (1,'A社',1),(2,'B社',0)");
        jdbc.update("INSERT INTO dbo.M_Role VALUES (1,'ADMIN','管理者',1),(2,'READER','発注参照者',1),(3,'STOPPED','停止ロール',0)");
        jdbc.update("INSERT INTO dbo.M_Permission VALUES (1,'role_assignment','manage','SYSTEM',1),(2,'purchase_order','read','DATA',1)");
        jdbc.update("INSERT INTO dbo.R_RolePermission VALUES (1,1,1),(2,2,1)");
        jdbc.update("INSERT INTO dbo.M_DataScope VALUES (1,'SYSTEM','全体管理','SYSTEM',NULL,NULL,1),(2,'A','A社全体','COMPANY',1,NULL,1),(3,'B','B社全体','COMPANY',2,NULL,1)");
        jdbc.update("INSERT INTO dbo.R_UserRoleAssignment(AppUser_ID,Role_ID,DataScope_ID,ValidFrom) VALUES (1,1,1,?)",NOW.minusDays(1));
        login(1);
    }
    void login(long id) { SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
        new ErpPrincipal(id,id==1?"ADMIN":"USER","利用者","v1"),null,List.of())); }
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }
    RoleAssignmentService.CreateRequest request() { return new RoleAssignmentService.CreateRequest(2L,2L,NOW,null); }

    @Test void administratorCanGrantAndRevokeWithAuditInSameTransaction() {
        var created=service.create(2,request());
        assertTrue(created.active()); assertEquals("発注参照者",created.roleName());
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM dbo.T_AuthorizationAssignmentAudit",Integer.class));
        login(2); assertDoesNotThrow(()->authorization.requireData("purchase_order","read",new AuthorizationService.DataTarget(1L,null,2L)));
        login(1); service.revoke(2,created.id(),new RoleAssignmentService.RevokeRequest(created.version()));
        assertFalse(service.assignments(2).getFirst().active());
        assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM dbo.T_AuthorizationAssignmentAudit",Integer.class));
        login(2); assertThrows(AccessDeniedException.class,()->authorization.requireData("purchase_order","read",new AuthorizationService.DataTarget(1L,null,2L)));
    }
    @Test void generalUserCannotReadCatalogOrChangeAssignments() {
        login(2);
        assertThrows(AccessDeniedException.class,()->service.options());
        assertThrows(AccessDeniedException.class,()->service.users(""));
        assertThrows(AccessDeniedException.class,()->service.assignments(1));
        assertThrows(AccessDeniedException.class,()->service.create(1,request()));
        assertThrows(AccessDeniedException.class,()->service.revoke(1,1,new RoleAssignmentService.RevokeRequest("AAAAAAAAAAE=")));
    }
    @Test void administratorCannotModifyOwnPrivileges() {
        assertThrows(AccessDeniedException.class,()->service.create(1,request()));
        assertThrows(AccessDeniedException.class,()->service.revoke(1,1,new RoleAssignmentService.RevokeRequest("AAAAAAAAAAE=")));
    }
    @Test void invalidPeriodScopeAndInactiveTargetsAreRejected() {
        assertThrows(IllegalArgumentException.class,()->service.create(2,new RoleAssignmentService.CreateRequest(2L,2L,NOW,NOW)));
        assertThrows(IllegalArgumentException.class,()->service.create(2,new RoleAssignmentService.CreateRequest(2L,1L,NOW,null)));
        assertThrows(IllegalArgumentException.class,()->service.create(2,new RoleAssignmentService.CreateRequest(2L,3L,NOW,null)));
        assertThrows(IllegalArgumentException.class,()->service.create(3,request()));
        assertThrows(IllegalArgumentException.class,()->service.create(2,new RoleAssignmentService.CreateRequest(3L,2L,NOW,null)));
    }
    @Test void overlappingAssignmentRejectedButAdjacentPeriodsAreAllowed() {
        service.create(2,new RoleAssignmentService.CreateRequest(2L,2L,NOW,NOW.plusDays(1)));
        assertThrows(ApiBusinessException.class,()->service.create(2,request()));
        service.create(2,new RoleAssignmentService.CreateRequest(2L,2L,NOW.plusDays(1),null));
        assertEquals(2,service.assignments(2).size());
    }
    @Test void staleVersionOrWrongUserCannotRevokeAssignment() {
        var created=service.create(2,request());
        jdbc.update("UPDATE dbo.R_UserRoleAssignment SET VersionNo=X'0000000000000002' WHERE UserRoleAssignment_ID=?",created.id());
        assertThrows(ApiBusinessException.class,()->service.revoke(2,created.id(),new RoleAssignmentService.RevokeRequest(created.version())));
        assertThrows(ApiBusinessException.class,()->service.revoke(3,created.id(),new RoleAssignmentService.RevokeRequest(created.version())));
        assertTrue(service.assignments(2).getFirst().active());
    }
    @Test void auditFailureRollsBackAssignment() {
        jdbc.execute("DROP TABLE dbo.T_AuthorizationAssignmentAudit");
        assertThrows(org.springframework.dao.DataAccessException.class,()->service.create(2,request()));
        assertTrue(service.assignments(2).isEmpty());
    }
    @Test void catalogsAndUserSearchReturnUsefulNamesAndEscapeWildcards() {
        assertEquals(2,service.options().roles().size());
        assertEquals(2,service.options().scopes().size());
        assertEquals("A社",service.options().scopes().stream().filter(s->s.id()==2).findFirst().orElseThrow().companyName());
        assertEquals(1,service.users("一般").size());
        assertTrue(service.users("%").isEmpty());
        assertTrue(service.users("_").isEmpty());
    }
}
