package com.erp.online.security;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuthorizationService {
    private final JdbcTemplate jdbc;
    private final Clock clock;
    public AuthorizationService(JdbcTemplate jdbc,Clock clock) { this.jdbc=jdbc; this.clock=clock; }

    public record Grant(String resource,String action,String scopeType,Long companyId,Long departmentId) {}
    public record DataTarget(Long companyId,Long departmentId,Long ownerUserId) {}

    public ErpPrincipal currentUser() {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if (auth==null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof ErpPrincipal))
            throw new AuthenticationCredentialsNotFoundException("認証が必要です。");
        return (ErpPrincipal) auth.getPrincipal();
    }

    public List<Grant> grants() {
        var at=now();
        return jdbc.query("""
                SELECT DISTINCT ResourceCode,ActionCode,ScopeType,Company_ID,Department_ID
                FROM dbo.V_AuthorizationGrant WHERE AppUser_ID=?
                  AND ValidFrom<=? AND (ValidTo IS NULL OR ?<ValidTo)
                ORDER BY ResourceCode,ActionCode,ScopeType,Company_ID,Department_ID
                """,(rs,n)->new Grant(rs.getString("ResourceCode"),rs.getString("ActionCode"),rs.getString("ScopeType"),
                rs.getObject("Company_ID",Long.class),rs.getObject("Department_ID",Long.class)),
                currentUser().userId(),at,at);
    }

    public void requireSystem(String resource,String action) {
        if (grants().stream().noneMatch(g->g.resource().equals(resource) && g.action().equals(action) && g.scopeType().equals("SYSTEM")))
            throw new AccessDeniedException("この管理操作の権限がありません。");
    }

    public void requireFeature(String resource,String action) {
        if (grants().stream().noneMatch(g -> g.resource().equals(resource) && g.action().equals(action) && !g.scopeType().equals("SYSTEM")))
            throw new AccessDeniedException("この機能の権限がありません。");
    }

    /** 会社帰属未移行の既存機能専用。同じ全社ロール割当の中に明示的な旧データ権限も必要。 */
    public boolean systemAllowed(String actor,String resource,String action) {
        if (actor == null || actor.isBlank()) return false;
        var at=now();
        Integer count=jdbc.queryForObject("""
            SELECT COUNT(*) FROM dbo.V_AuthorizationGrant g
            JOIN dbo.M_AppUser u ON u.AppUser_ID=g.AppUser_ID
            WHERE u.UserCode=? AND g.ResourceCode=? AND g.ActionCode=? AND g.ScopeType='SYSTEM'
              AND g.ValidFrom<=? AND (g.ValidTo IS NULL OR ?<g.ValidTo)
            """,Integer.class,actor,resource,action,at,at);
        return count!=null && count>0;
    }

    public boolean legacyAllowed(String actor,String resource,String action) {
        if (actor==null || actor.isBlank()) return false;
        var at=now();
        Integer count=jdbc.queryForObject("""
            SELECT COUNT(*) FROM dbo.V_AuthorizationGrant g
            JOIN dbo.M_AppUser u ON u.AppUser_ID=g.AppUser_ID
            JOIN dbo.V_AuthorizationGrant marker ON marker.UserRoleAssignment_ID=g.UserRoleAssignment_ID
              AND marker.ResourceCode='legacy_data' AND marker.ActionCode='access'
              AND marker.ScopeType='ALL_COMPANIES'
            WHERE u.UserCode=? AND g.ResourceCode=? AND g.ActionCode=? AND g.ScopeType='ALL_COMPANIES'
              AND g.ValidFrom<=? AND (g.ValidTo IS NULL OR ?<g.ValidTo)
              AND marker.ValidFrom<=? AND (marker.ValidTo IS NULL OR ?<marker.ValidTo)
            """,Integer.class,actor,resource,action,at,at,at,at);
        return count!=null && count>0;
    }

    public boolean legacyAllowed(String resource,String action) {
        return legacyAllowed(currentUser().userCode(),resource,action);
    }

    public void requireLegacy(String resource,String action) {
        if (!legacyAllowed(resource,action)) throw new AccessDeniedException("この既存業務の全社アクセス権限がありません。");
    }

    public void requireData(String resource,String action,DataTarget target) {
        var user=currentUser();
        if (!validTarget(target) || grants().stream().noneMatch(g->matches(g,resource,action,target,user.userId())))
            throw new AccessDeniedException("対象データを操作する権限がありません。");
    }

    static boolean matches(Grant g,String resource,String action,DataTarget t,long userId) {
        if (t==null || t.companyId()==null || !g.resource().equals(resource) || !g.action().equals(action)) return false;
        return switch(g.scopeType()) {
            case "ALL_COMPANIES" -> true;
            case "COMPANY" -> t.companyId().equals(g.companyId());
            case "DEPARTMENT" -> t.companyId().equals(g.companyId()) && t.departmentId()!=null && t.departmentId().equals(g.departmentId());
            case "OWN" -> t.companyId().equals(g.companyId()) && t.ownerUserId()!=null && t.ownerUserId()==userId;
            default -> false;
        };
    }

    private boolean validTarget(DataTarget t) {
        if(t==null || t.companyId()==null) return false;
        Integer count=jdbc.queryForObject("""
                SELECT COUNT(*) FROM dbo.M_Company c WHERE c.Company_ID=? AND c.Active=1
                  AND (? IS NULL OR EXISTS (SELECT 1 FROM dbo.M_Department d
                       WHERE d.Company_ID=c.Company_ID AND d.Department_ID=? AND d.Active=1))
                """,Integer.class,t.companyId(),t.departmentId(),t.departmentId());
        return count!=null && count==1;
    }

    public OffsetDateTime now() { return OffsetDateTime.now(clock); }

    public List<Map<String,Object>> users() {
        requireSystem("app_user","manage");
        // 認証情報/ハッシュは返さない。管理一覧は件数を制限する。
        return jdbc.queryForList("SELECT TOP (100) AppUser_ID,UserCode,DisplayName,Active FROM dbo.M_AppUser ORDER BY AppUser_ID");
    }
}
