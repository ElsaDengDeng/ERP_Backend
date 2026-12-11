package com.erp.online.security;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/** H2ではSQL Server固有のDDL/ロックは検証せず、実ビューSQL・JDBCの認可条件を検証する。 */
class AuthorizationDatabaseTest {
    /** H2にないSQL ServerのCOUNT_BIGをテスト環境にだけ登録する。認可SQLはそのまま使用。 */
    public static class CountBig implements org.h2.api.AggregateFunction {
        private long count;
        @Override public void init(java.sql.Connection connection) {}
        @Override public int getType(int[] inputTypes) { return java.sql.Types.BIGINT; }
        @Override public void add(Object value) { if(value!=null) count++; }
        @Override public Object getResult() { return count; }
    }
    JdbcTemplate jdbc;
    AuthorizationService authorization;
    PurchaseOrderAuthorization purchaseOrders;
    static final OffsetDateTime NOW=OffsetDateTime.parse("2030-01-01T00:00:00Z");

    @BeforeEach void setup() throws Exception {
        var source=new DriverManagerDataSource("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MSSQLServer;DATABASE_TO_UPPER=false;DB_CLOSE_DELAY=-1","sa","");
        jdbc=new JdbcTemplate(source);
        jdbc.execute("CREATE AGGREGATE COUNT_BIG FOR 'com.erp.online.security.AuthorizationDatabaseTest$CountBig'");
        jdbc.execute("CREATE SCHEMA dbo");
        for(String sql:List.of(
            "CREATE TABLE dbo.M_Company(Company_ID BIGINT PRIMARY KEY,Name NVARCHAR(100),Active BIT)",
            "CREATE TABLE dbo.M_Department(Department_ID BIGINT PRIMARY KEY,Company_ID BIGINT,Active BIT)",
            "CREATE TABLE dbo.M_AppUser(AppUser_ID BIGINT PRIMARY KEY,UserCode VARCHAR(50),DisplayName NVARCHAR(100),Active BIT)",
            "CREATE TABLE dbo.M_Role(Role_ID BIGINT PRIMARY KEY,Active BIT)",
            "CREATE TABLE dbo.M_Permission(Permission_ID BIGINT PRIMARY KEY,ResourceCode VARCHAR(80),ActionCode VARCHAR(30),ScopeKind VARCHAR(6),Active BIT)",
            "CREATE TABLE dbo.R_RolePermission(Role_ID BIGINT,Permission_ID BIGINT,Active BIT)",
            "CREATE TABLE dbo.M_DataScope(DataScope_ID BIGINT PRIMARY KEY,ScopeType VARCHAR(20),Company_ID BIGINT,Department_ID BIGINT,Active BIT)",
            "CREATE TABLE dbo.R_UserRoleAssignment(UserRoleAssignment_ID BIGINT PRIMARY KEY,AppUser_ID BIGINT,Role_ID BIGINT,DataScope_ID BIGINT,ValidFrom TIMESTAMP WITH TIME ZONE,ValidTo TIMESTAMP WITH TIME ZONE,Active BIT)",
            "CREATE TABLE dbo.M_Project(Project_ID BIGINT PRIMARY KEY,Project_Name NVARCHAR(100))",
            "CREATE TABLE dbo.M_Supplier(Supplier_ID BIGINT PRIMARY KEY,Supplier_Name NVARCHAR(100))",
            "CREATE TABLE dbo.E_PurchaseOrder(PurchaseOrder_ID BIGINT PRIMARY KEY,PurchaseOrder_No VARCHAR(30),Project_ID BIGINT,Supplier_ID BIGINT,PurchaseOrder_Date DATE,PurchaseOrder_CurrencyCode VARCHAR(3),PurchaseOrder_StatusCode VARCHAR(30),Company_ID BIGINT,Department_ID BIGINT,OwnerUser_ID BIGINT)",
            "CREATE TABLE dbo.E_PurchaseOrderDetail(PurchaseOrder_ID BIGINT,PurchaseOrderDetail_RequestedDeliveryDate DATE)"
        )) jdbc.execute(sql);
        // 作成SQLそのものからビュー定義を読み、テスト専用の別実装へ置き換えない。
        try(var resource=getClass().getResourceAsStream("/Authorization_Create.sql")) {
            assertNotNull(resource,"Authorization_Create.sql must be a test resource");
            var matcher=Pattern.compile("EXEC sys\\.sp_executesql N'([\\s\\S]*?)';").matcher(new String(resource.readAllBytes(),StandardCharsets.UTF_8));
            assertTrue(matcher.find()); jdbc.execute(matcher.group(1).replace("''","'"));
        }
        jdbc.update("INSERT INTO dbo.M_Company VALUES (1,'A',1),(2,'B',1)");
        jdbc.update("INSERT INTO dbo.M_Department VALUES (10,1,1),(11,1,1),(20,2,1)");
        jdbc.update("INSERT INTO dbo.M_AppUser VALUES (1,'TANAKA','田中',1),(2,'USER','一般',1),(3,'ADMIN','管理者',1)");
        jdbc.update("INSERT INTO dbo.M_Role VALUES (1,1),(2,1),(3,1)");
        jdbc.update("INSERT INTO dbo.M_Permission VALUES (1,'purchase_order','read','DATA',1),(2,'purchase_order','approve','DATA',1),(3,'app_user','manage','SYSTEM',1)");
        jdbc.update("INSERT INTO dbo.R_RolePermission VALUES (1,2,1),(2,1,1),(3,3,1),(3,1,1)");
        jdbc.update("INSERT INTO dbo.M_DataScope VALUES (1,'COMPANY',1,NULL,1),(2,'COMPANY',2,NULL,1),(3,'OWN',1,NULL,1),(4,'SYSTEM',NULL,NULL,1),(5,'ALL_COMPANIES',NULL,NULL,1),(6,'DEPARTMENT',1,10,1)");
        assignment(1,1,1,1,NOW.minusDays(1),null);
        assignment(2,1,2,2,NOW.minusDays(1),null);
        assignment(3,2,2,3,NOW.minusDays(1),null);
        assignment(4,3,3,4,NOW.minusDays(1),null);
        jdbc.update("INSERT INTO dbo.M_Project VALUES (1,'案件')");
        jdbc.update("INSERT INTO dbo.M_Supplier VALUES (1,'仕入先')");
        Long[][] targets={{1L,10L,1L},{2L,20L,2L},{1L,11L,2L},{null,null,null},{1L,null,null}};
        for(int id=1;id<=5;id++) jdbc.update("INSERT INTO dbo.E_PurchaseOrder VALUES (?,?,1,1,'2030-01-01','JPY','ORDERED',?,?,?)",
            id,"PO"+id,targets[id-1][0],targets[id-1][1],targets[id-1][2]);
        var clock=Clock.fixed(NOW.toInstant(),ZoneOffset.UTC);
        authorization=new AuthorizationService(jdbc,clock);
        purchaseOrders=new PurchaseOrderAuthorization(new NamedParameterJdbcTemplate(source),authorization);
        login(1);
    }
    void login(long id) {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
            new ErpPrincipal(id,id==1?"TANAKA":id==2?"USER":"ADMIN","User "+id,"v1"),null,List.of()));
    }
    void assignment(long id,long user,long role,long scope,OffsetDateTime from,OffsetDateTime to) {
        jdbc.update("INSERT INTO dbo.R_UserRoleAssignment VALUES (?,?,?,?,?,?,1)",id,user,role,scope,from,to);
    }
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); if(jdbc!=null) jdbc.execute("SHUTDOWN"); }
    @Test void companyPermissionsDoNotCombineAcrossAssignments() {
        assertDoesNotThrow(()->purchaseOrders.require(1,"approve",false));
        assertDoesNotThrow(()->purchaseOrders.require(2,"read",false));
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(2,"approve",false));
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(1,"read",false));
    }
    @Test void listFiltersBeforePaginationAndCountsOnlyAuthorizedRows() {
        var page=purchaseOrders.findAll(PageRequest.of(0,1,Sort.by("orderDate")));
        assertEquals(1,page.getTotalElements()); assertEquals(2L,page.getContent().getFirst().purchaseOrderId());
        assertEquals("ORDER_CREATED",page.getContent().getFirst().statusCode());
    }
    @Test void ownScopeDoesNotExposeOtherOwnersOrUnknownCompanies() {
        login(2);
        assertDoesNotThrow(()->purchaseOrders.require(3,"read",false));
        for(long id:new long[]{1,2,4,5}) assertThrows(AccessDeniedException.class,()->purchaseOrders.require(id,"read",false));
        assertEquals(1,purchaseOrders.findAll(PageRequest.of(0,10)).getTotalElements());
    }
    @Test void systemRoleDoesNotReceiveDataPermissionsFromSameRole() {
        login(3);
        assertDoesNotThrow(()->authorization.requireSystem("app_user","manage"));
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(1,"read",false));
        assertEquals(0,purchaseOrders.findAll(PageRequest.of(0,10)).getTotalElements());
    }
    @Test void expiredFutureAndDisabledGrantsAreNotUsed() {
        jdbc.update("UPDATE dbo.R_UserRoleAssignment SET ValidTo=? WHERE UserRoleAssignment_ID=2",NOW);
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(2,"read",false));
        jdbc.update("UPDATE dbo.R_UserRoleAssignment SET ValidTo=NULL,ValidFrom=? WHERE UserRoleAssignment_ID=2",NOW.plusSeconds(1));
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(2,"read",false));
        jdbc.update("UPDATE dbo.R_UserRoleAssignment SET ValidFrom=?,Active=0 WHERE UserRoleAssignment_ID=2",NOW);
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(2,"read",false));
    }
    @Test void companyAndDepartmentDisableApplyEvenToAllCompanyGrant() {
        assignment(5,1,2,5,NOW,null);
        jdbc.update("UPDATE dbo.M_Company SET Active=0 WHERE Company_ID=2");
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(2,"read",false));
        jdbc.update("UPDATE dbo.M_Department SET Active=0 WHERE Department_ID=10");
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(1,"read",false));
        assertEquals(2,purchaseOrders.findAll(PageRequest.of(0,10)).getTotalElements());
    }
    @Test void departmentScopeAndDuplicateAssignmentsDoNotDuplicateRows() {
        jdbc.update("UPDATE dbo.R_UserRoleAssignment SET Active=0 WHERE AppUser_ID=1");
        assignment(5,1,2,6,NOW,null); assignment(6,1,2,6,NOW.minusHours(1),null);
        assertDoesNotThrow(()->purchaseOrders.require(1,"read",false));
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(3,"read",false));
        assertEquals(1,purchaseOrders.findAll(PageRequest.of(0,10)).getTotalElements());
    }
    @Test void rolePermissionAndUserRevocationAreImmediate() {
        jdbc.update("UPDATE dbo.R_RolePermission SET Active=0 WHERE Role_ID=2");
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(2,"read",false));
        jdbc.update("UPDATE dbo.R_RolePermission SET Active=1 WHERE Role_ID=2");
        jdbc.update("UPDATE dbo.M_AppUser SET Active=0 WHERE AppUser_ID=1");
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(2,"read",false));
    }
    @Test void sortAndPageLimitsCannotInjectSqlOrFetchUnboundedRows() {
        assertThrows(IllegalArgumentException.class,()->purchaseOrders.findAll(PageRequest.of(0,1000)));
        assertThrows(IllegalArgumentException.class,()->purchaseOrders.findAll(PageRequest.of(0,10,Sort.by("id; DROP TABLE dbo.M_AppUser"))));
    }

    void legacyRole() {
        jdbc.update("INSERT INTO dbo.M_Role VALUES (4,1)");
        jdbc.update("INSERT INTO dbo.M_Permission VALUES (4,'legacy_data','access','DATA',1)");
        jdbc.update("INSERT INTO dbo.R_RolePermission VALUES (4,1,1),(4,2,1),(4,4,1)");
        assignment(5,1,4,5,NOW,null);
    }
    @Test void explicitLegacyRoleCanReadOldUnassignedRowsWithoutExpandingOtherUsers() {
        legacyRole();
        assertTrue(authorization.legacyAllowed("purchase_order","read"));
        assertDoesNotThrow(()->purchaseOrders.require(4,"read",false));
        assertEquals(5,purchaseOrders.findAll(PageRequest.of(0,10)).getTotalElements());
        login(2);
        assertFalse(authorization.legacyAllowed("purchase_order","read"));
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(4,"read",false));
        assertEquals(1,purchaseOrders.findAll(PageRequest.of(0,10)).getTotalElements());
    }
    @Test void legacyMarkerCannotBeCombinedWithPermissionsFromAnotherAssignment() {
        jdbc.update("INSERT INTO dbo.M_Role VALUES (4,1)");
        jdbc.update("INSERT INTO dbo.M_Permission VALUES (4,'legacy_data','access','DATA',1)");
        jdbc.update("INSERT INTO dbo.R_RolePermission VALUES (4,4,1)");
        assignment(5,1,4,5,NOW,null);
        assignment(6,1,2,5,NOW,null);
        assertFalse(authorization.legacyAllowed("purchase_order","read"));
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(4,"read",false));
    }
    @Test void legacyRoleRevocationImmediatelyDisablesActorAndInteractiveAccess() {
        legacyRole();
        assertTrue(authorization.legacyAllowed("TANAKA","purchase_order","approve"));
        jdbc.update("UPDATE dbo.R_UserRoleAssignment SET Active=0 WHERE UserRoleAssignment_ID=5");
        assertFalse(authorization.legacyAllowed("TANAKA","purchase_order","approve"));
        assertThrows(AccessDeniedException.class,()->purchaseOrders.require(4,"read",false));
    }
}
