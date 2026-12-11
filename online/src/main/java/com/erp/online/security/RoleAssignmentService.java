package com.erp.online.security;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.erp.online.shared.exception.ApiBusinessException;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;

@Service
public class RoleAssignmentService {
    private final JdbcTemplate jdbc;
    private final AuthorizationService authorization;
    public RoleAssignmentService(JdbcTemplate jdbc, AuthorizationService authorization) {
        this.jdbc = jdbc;
        this.authorization = authorization;
    }
    public record User(long id, String code, String name, boolean active) {}
    public record Role(long id, String code, String name, List<String> scopeKinds, List<String> permissions) {}
    public record Scope(long id, String code, String name, String type, String companyName, String departmentName) {}
    public record Options(List<Role> roles, List<Scope> scopes) {}
    public record Assignment(long id, long userId, long roleId, String roleName, long scopeId, String scopeName,
            String scopeType, OffsetDateTime validFrom, OffsetDateTime validTo, boolean active, String version) {}
    public record CreateRequest(@NotNull @Positive Long roleId, @NotNull @Positive Long scopeId,
            @NotNull OffsetDateTime validFrom, OffsetDateTime validTo) {}
    public record RevokeRequest(@NotNull @Pattern(regexp="[A-Za-z0-9+/]{11}=") String version) {}

    private void requireAdmin() { authorization.requireSystem("role_assignment", "manage"); }
    private void requireOtherUser(long userId) {
        if (authorization.currentUser().userId() == userId)
            throw new AccessDeniedException("自分自身の権限は変更できません。別の管理者へ依頼してください。");
    }
    @Transactional(readOnly = true)
    public List<User> users(String query) {
        requireAdmin();
        if (query == null || query.length() > 100) throw new IllegalArgumentException("検索語は100文字以内で指定してください。");
        String pattern = "%" + query.replace("~", "~~").replace("%", "~%").replace("_", "~_").replace("[", "~[") + "%";
        return jdbc.query("""
            SELECT TOP (100) AppUser_ID,UserCode,DisplayName,Active FROM dbo.M_AppUser
            WHERE UserCode LIKE ? ESCAPE '~' OR DisplayName LIKE ? ESCAPE '~' ORDER BY UserCode
            """, (rs,n) -> new User(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getBoolean(4)), pattern, pattern);
    }
    @Transactional(readOnly = true)
    public Options options() {
        requireAdmin();
        record Permission(long roleId, String kind, String code) {}
        var permissions = jdbc.query("""
            SELECT rp.Role_ID,p.ScopeKind,p.ResourceCode,p.ActionCode
            FROM dbo.R_RolePermission rp JOIN dbo.M_Permission p ON p.Permission_ID=rp.Permission_ID
            WHERE rp.Active=1 AND p.Active=1 ORDER BY rp.Role_ID,p.ResourceCode,p.ActionCode
            """, (rs,n) -> new Permission(rs.getLong(1),rs.getString(2),rs.getString(3)+"."+rs.getString(4)));
        var roles = jdbc.query("SELECT Role_ID,Code,Name FROM dbo.M_Role WHERE Active=1 ORDER BY Name,Code",
            (rs,n) -> {
                long roleId=rs.getLong(1);
                return new Role(roleId,rs.getString(2),rs.getString(3),
                    permissions.stream().filter(p -> p.roleId()==roleId).map(Permission::kind).distinct().toList(),
                    permissions.stream().filter(p -> p.roleId()==roleId).map(Permission::code).toList());
            });
        var scopes = jdbc.query("""
            SELECT s.DataScope_ID,s.Code,s.Name,s.ScopeType,c.Name AS CompanyName,d.Name AS DepartmentName
            FROM dbo.M_DataScope s
            LEFT JOIN dbo.M_Company c ON c.Company_ID=s.Company_ID
            LEFT JOIN dbo.M_Department d ON d.Company_ID=s.Company_ID AND d.Department_ID=s.Department_ID
            WHERE s.Active=1 AND (s.Company_ID IS NULL OR c.Active=1)
              AND (s.Department_ID IS NULL OR d.Active=1)
            ORDER BY s.ScopeType,c.Name,d.Name,s.Name
            """, (rs,n) -> new Scope(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6)));
        return new Options(roles,scopes);
    }
    private static final String SELECT = """
        SELECT a.UserRoleAssignment_ID,a.AppUser_ID,a.Role_ID,r.Name AS RoleName,
               a.DataScope_ID,s.Name AS ScopeName,s.ScopeType,a.ValidFrom,a.ValidTo,a.Active,a.VersionNo
        FROM dbo.R_UserRoleAssignment a
        JOIN dbo.M_Role r ON r.Role_ID=a.Role_ID
        JOIN dbo.M_DataScope s ON s.DataScope_ID=a.DataScope_ID
        """;
    private static final RowMapper<Assignment> MAPPER = (rs,n) -> new Assignment(
        rs.getLong("UserRoleAssignment_ID"),rs.getLong("AppUser_ID"),rs.getLong("Role_ID"),rs.getString("RoleName"),
        rs.getLong("DataScope_ID"),rs.getString("ScopeName"),rs.getString("ScopeType"),
        rs.getObject("ValidFrom",OffsetDateTime.class),rs.getObject("ValidTo",OffsetDateTime.class),rs.getBoolean("Active"),
        Base64.getEncoder().encodeToString(rs.getBytes("VersionNo")));
    @Transactional(readOnly = true)
    public List<Assignment> assignments(long userId) {
        requireAdmin();
        return jdbc.query(SELECT+" WHERE a.AppUser_ID=? ORDER BY a.Active DESC,a.ValidFrom DESC,a.UserRoleAssignment_ID DESC",MAPPER,userId);
    }

    @Transactional
    public Assignment create(long userId, CreateRequest request) {
        requireAdmin(); requireOtherUser(userId);
        if (request.roleId()==null || request.scopeId()==null || request.validFrom()==null
                || (request.validTo()!=null && !request.validFrom().isBefore(request.validTo())))
            throw new IllegalArgumentException("ロール・データ範囲と正しい有効期間を指定してください。");
        if (jdbc.queryForObject("SELECT COUNT(*) FROM dbo.M_AppUser WITH (UPDLOCK,HOLDLOCK) WHERE AppUser_ID=? AND Active=1",Integer.class,userId)!=1)
            throw new IllegalArgumentException("有効なユーザーを選択してください。");
        if (jdbc.queryForObject("SELECT COUNT(*) FROM dbo.M_Role WITH (UPDLOCK,HOLDLOCK) WHERE Role_ID=? AND Active=1",Integer.class,request.roleId())!=1)
            throw new IllegalArgumentException("有効なロールを選択してください。");
        var kinds = jdbc.query("""
            SELECT p.ScopeKind FROM dbo.R_RolePermission rp WITH (UPDLOCK,HOLDLOCK)
            JOIN dbo.M_Permission p WITH (UPDLOCK,HOLDLOCK) ON p.Permission_ID=rp.Permission_ID
            WHERE rp.Role_ID=? AND rp.Active=1 AND p.Active=1
            """,(rs,n)->rs.getString(1),request.roleId());
        var scope = jdbc.query("""
            SELECT s.ScopeType FROM dbo.M_DataScope s WITH (UPDLOCK,HOLDLOCK)
            LEFT JOIN dbo.M_Company c WITH (UPDLOCK,HOLDLOCK) ON c.Company_ID=s.Company_ID
            LEFT JOIN dbo.M_Department d WITH (UPDLOCK,HOLDLOCK) ON d.Company_ID=s.Company_ID AND d.Department_ID=s.Department_ID
            WHERE s.DataScope_ID=? AND s.Active=1
              AND (s.Company_ID IS NULL OR c.Active=1) AND (s.Department_ID IS NULL OR d.Active=1)
            """,(rs,n)->rs.getString(1),request.scopeId());
        if (scope.size()!=1 || !kinds.contains(scope.getFirst().equals("SYSTEM") ? "SYSTEM" : "DATA"))
            throw new IllegalArgumentException("ロールの操作権限に対応する有効なデータ範囲を選択してください。");
        // 同一組合せの重複期間を避ける。開始を含み終了を含まない。
        Integer overlaps=jdbc.queryForObject("""
            SELECT COUNT(*) FROM dbo.R_UserRoleAssignment WITH (UPDLOCK,HOLDLOCK)
            WHERE AppUser_ID=? AND Role_ID=? AND DataScope_ID=? AND Active=1
              AND (? IS NULL OR ValidFrom<?) AND (ValidTo IS NULL OR ?<ValidTo)
            """,Integer.class,userId,request.roleId(),request.scopeId(),request.validTo(),request.validTo(),request.validFrom());
        if (overlaps!=null && overlaps>0) throw ApiBusinessException.conflict("同じロール・範囲の有効期間が重複しています。");
        var actor=authorization.currentUser(); var now=authorization.now();
        var key=new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement=connection.prepareStatement("""
                INSERT INTO dbo.R_UserRoleAssignment(AppUser_ID,Role_ID,DataScope_ID,ValidFrom,ValidTo,CreatedAt,CreatedBy,UpdatedAt,UpdatedBy)
                VALUES(?,?,?,?,?,?,?,?,?)
                """, new String[]{"UserRoleAssignment_ID"});
            statement.setLong(1,userId); statement.setLong(2,request.roleId()); statement.setLong(3,request.scopeId());
            statement.setObject(4,request.validFrom()); statement.setObject(5,request.validTo(),Types.TIMESTAMP_WITH_TIMEZONE);
            statement.setObject(6,now); statement.setString(7,actor.userCode());
            statement.setObject(8,now); statement.setString(9,actor.userCode()); return statement;
        },key);
        if (key.getKey()==null) throw new IllegalStateException("割当IDを取得できませんでした。");
        long id=key.getKey().longValue();
        audit(id,"ASSIGN",actor,now);
        return jdbc.queryForObject(SELECT+" WHERE a.UserRoleAssignment_ID=?",MAPPER,id);
    }
    @Transactional
    public void revoke(long userId,long assignmentId, RevokeRequest request) {
        requireAdmin(); requireOtherUser(userId);
        byte[] version;
        try { version=Base64.getDecoder().decode(request.version()); }
        catch (RuntimeException e) { throw new IllegalArgumentException("更新確認用の版が不正です。"); }
        if (version.length!=8) throw new IllegalArgumentException("更新確認用の版が不正です。");
        var actor=authorization.currentUser(); var now=authorization.now();
        int updated=jdbc.update("""
            UPDATE dbo.R_UserRoleAssignment SET Active=0,UpdatedAt=?,UpdatedBy=?
            WHERE UserRoleAssignment_ID=? AND AppUser_ID=? AND Active=1 AND VersionNo=?
            """,now,actor.userCode(),assignmentId,userId,version);
        if(updated!=1) throw ApiBusinessException.conflict("割当が変更または取消されています。再読込して確認してください。");
        audit(assignmentId,"REVOKE",actor,now);
    }
    private void audit(long assignmentId,String operation,ErpPrincipal actor,OffsetDateTime now) {
        int inserted=jdbc.update("""
            INSERT INTO dbo.T_AuthorizationAssignmentAudit
              (Operation,ActorUser_ID,ActorCode,TargetUser_ID,TargetCode,UserRoleAssignment_ID,
               Role_ID,RoleCode,DataScope_ID,ScopeCode,ValidFrom,ValidTo,AssignmentActive,OccurredAt)
            SELECT ?,?,?,a.AppUser_ID,u.UserCode,a.UserRoleAssignment_ID,a.Role_ID,r.Code,
                   a.DataScope_ID,s.Code,a.ValidFrom,a.ValidTo,a.Active,?
            FROM dbo.R_UserRoleAssignment a
            JOIN dbo.M_AppUser u ON u.AppUser_ID=a.AppUser_ID
            JOIN dbo.M_Role r ON r.Role_ID=a.Role_ID
            JOIN dbo.M_DataScope s ON s.DataScope_ID=a.DataScope_ID
            WHERE a.UserRoleAssignment_ID=?
            """,operation,actor.userId(),actor.userCode(),now,assignmentId);
        if(inserted!=1) throw new IllegalStateException("権限変更の監査記録を保存できませんでした。");
    }
}
